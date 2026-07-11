package com.toolfinity.burp;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.handler.ResponseReceivedAction;
import burp.api.montoya.http.message.requests.HttpRequest;
import burp.api.montoya.proxy.http.InterceptedRequest;
import burp.api.montoya.proxy.http.ProxyRequestHandler;
import burp.api.montoya.proxy.http.ProxyRequestReceivedAction;
import burp.api.montoya.proxy.http.ProxyRequestToBeSentAction;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.concurrent.atomic.AtomicLong;
import java.util.prefs.Preferences;

/**
 * A small Burp Suite extension that sets, replaces, or removes one request
 * header on every outbound HTTP request made by any Burp tool.
 */
public final class QuickHeaderModifierExtension implements BurpExtension, HttpHandler, ProxyRequestHandler {
    private static final String EXTENSION_NAME = "Quick Header Modifier";
    private static final String PREF_ENABLED = "enabled";
    private static final String PREF_HEADER_NAME = "headerName";
    private static final String PREF_HEADER_VALUE = "headerValue";
    private static final String PREF_REMOVE = "removeHeader";

    private final Preferences preferences = Preferences.userNodeForPackage(QuickHeaderModifierExtension.class);
    private final AtomicLong modifiedRequestCount = new AtomicLong();

    private volatile boolean modifierEnabled;
    private volatile boolean removeHeader;
    private volatile String activeHeaderName;
    private volatile String activeHeaderValue;

    private MontoyaApi api;
    private JToggleButton masterToggle;
    private JTextField headerNameField;
    private JTextArea headerValueArea;
    private JCheckBox removeHeaderCheckBox;
    private JLabel statusLabel;
    private JLabel counterLabel;

    public QuickHeaderModifierExtension() {
        // Burp requires a public no-argument constructor.
    }

    @Override
    public void initialize(MontoyaApi api) {
        this.api = api;
        api.extension().setName(EXTENSION_NAME);

        loadPreferences();

        JPanel panel = createUserInterface();
        api.userInterface().applyThemeToComponent(panel);
        api.userInterface().registerSuiteTab("Quick Header", panel);
        api.http().registerHttpHandler(this);
        api.proxy().registerRequestHandler(this);

        api.logging().logToOutput(EXTENSION_NAME + " loaded. Status: "
                + (modifierEnabled ? "ON" : "OFF") + ", header: " + activeHeaderName);
    }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent requestToBeSent) {
        // Applies to Repeater, Intruder, Scanner, extensions, and every other Burp HTTP tool.
        return RequestToBeSentAction.continueWith(applyModification(requestToBeSent));
    }

    @Override
    public ProxyRequestReceivedAction handleRequestReceived(InterceptedRequest interceptedRequest) {
        // Modify immediately when Proxy receives the request so the changed header is visible
        // inside Proxy > Intercept before the user presses Forward.
        return ProxyRequestReceivedAction.continueWith(applyModification(interceptedRequest));
    }

    @Override
    public ProxyRequestToBeSentAction handleRequestToBeSent(InterceptedRequest interceptedRequest) {
        // The request was already modified in handleRequestReceived. Continue with any manual
        // changes the user made in the Intercept editor. The global HTTP handler provides the
        // final idempotent safety pass before transmission.
        return ProxyRequestToBeSentAction.continueWith(interceptedRequest);
    }

    private HttpRequest applyModification(HttpRequest request) {
        if (!modifierEnabled) {
            return request;
        }

        String headerName = activeHeaderName == null ? "" : activeHeaderName.trim();
        if (headerName.isEmpty() || containsInvalidHeaderNameCharacter(headerName)) {
            return request;
        }

        HttpRequest modifiedRequest;
        if (removeHeader) {
            if (!request.hasHeader(headerName)) {
                return request;
            }
            modifiedRequest = request.withRemovedHeader(headerName);
        } else {
            String headerValue = activeHeaderValue == null ? "" : activeHeaderValue;
            if (request.hasHeader(headerName, headerValue)) {
                return request;
            }
            modifiedRequest = request.withHeader(headerName, headerValue);
        }

        long count = modifiedRequestCount.incrementAndGet();
        if (count == 1 || count % 25 == 0) {
            SwingUtilities.invokeLater(this::refreshCounterLabel);
        }
        return modifiedRequest;
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived responseReceived) {
        // This extension intentionally leaves responses untouched.
        return ResponseReceivedAction.continueWith(responseReceived);
    }

    private JPanel createUserInterface() {
        JPanel root = new JPanel(new BorderLayout(12, 12));
        root.setBorder(BorderFactory.createEmptyBorder(18, 18, 18, 18));

        root.add(createTopPanel(), BorderLayout.NORTH);
        root.add(createEditorPanel(), BorderLayout.CENTER);
        root.add(createBottomPanel(), BorderLayout.SOUTH);

        refreshUiState();
        return root;
    }

    private JPanel createTopPanel() {
        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Quick Header Modifier");
        title.setFont(title.getFont().deriveFont(Font.BOLD, title.getFont().getSize2D() + 5f));
        top.add(title);
        top.add(Box.createVerticalStrut(6));

        JLabel explanation = new JLabel(
                "One-click ON/OFF. Visible in Proxy Intercept and applied to every Burp tool and every URL.");
        top.add(explanation);
        top.add(Box.createVerticalStrut(14));

        JPanel toggleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        masterToggle = new JToggleButton();
        masterToggle.setPreferredSize(new Dimension(290, 42));
        masterToggle.addActionListener(event -> {
            modifierEnabled = masterToggle.isSelected();
            preferences.putBoolean(PREF_ENABLED, modifierEnabled);
            refreshUiState();
            logStatus("Master switch changed");
        });
        toggleRow.add(masterToggle);
        toggleRow.add(Box.createHorizontalStrut(14));

        statusLabel = new JLabel();
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD));
        toggleRow.add(statusLabel);
        top.add(toggleRow);

        return top;
    }

    private JPanel createEditorPanel() {
        JPanel outer = new JPanel(new BorderLayout());
        outer.setBorder(BorderFactory.createTitledBorder("Header rule"));

        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        form.add(new JLabel("Header name:"), gbc);

        headerNameField = new JTextField(activeHeaderName, 35);
        gbc.gridx = 1;
        gbc.weightx = 1;
        form.add(headerNameField, gbc);

        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0;
        form.add(new JLabel("Header value:"), gbc);

        headerValueArea = new JTextArea(activeHeaderValue, 5, 35);
        headerValueArea.setLineWrap(true);
        headerValueArea.setWrapStyleWord(true);
        JScrollPane valueScroll = new JScrollPane(headerValueArea);
        valueScroll.setPreferredSize(new Dimension(500, 115));
        gbc.gridx = 1;
        gbc.weightx = 1;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        form.add(valueScroll, gbc);

        removeHeaderCheckBox = new JCheckBox("Remove this header instead of setting it", removeHeader);
        removeHeaderCheckBox.addActionListener(event -> headerValueArea.setEnabled(!removeHeaderCheckBox.isSelected()));
        gbc.gridx = 1;
        gbc.gridy = 2;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(removeHeaderCheckBox, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));

        JButton saveButton = new JButton("Save / Apply");
        saveButton.addActionListener(event -> saveAndApply());
        buttons.add(saveButton);

        JButton userAgentButton = new JButton("Use User-Agent");
        userAgentButton.addActionListener(event -> {
            headerNameField.setText("User-Agent");
            removeHeaderCheckBox.setSelected(false);
            headerValueArea.setEnabled(true);
            headerValueArea.requestFocusInWindow();
        });
        buttons.add(userAgentButton);

        JButton hackerOneButton = new JButton("Set HackerOne");
        hackerOneButton.addActionListener(event -> {
            headerNameField.setText("User-Agent");
            headerValueArea.setText("HackerOne");
            removeHeaderCheckBox.setSelected(false);
            headerValueArea.setEnabled(true);
            saveAndApply();
        });
        buttons.add(hackerOneButton);

        gbc.gridx = 1;
        gbc.gridy = 3;
        form.add(buttons, gbc);

        JLabel tip = new JLabel(
                "The value is replaced when the header exists and added when it is missing. Responses are never modified.");
        gbc.gridx = 1;
        gbc.gridy = 4;
        gbc.insets = new Insets(4, 8, 8, 8);
        form.add(tip, gbc);

        outer.add(form, BorderLayout.CENTER);
        return outer;
    }

    private JPanel createBottomPanel() {
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setBorder(BorderFactory.createEmptyBorder(4, 4, 0, 4));

        counterLabel = new JLabel();
        refreshCounterLabel();
        bottom.add(counterLabel, BorderLayout.WEST);

        JLabel safety = new JLabel("Use only on systems you are authorized to test.");
        bottom.add(safety, BorderLayout.EAST);
        return bottom;
    }

    private void saveAndApply() {
        String proposedName = headerNameField.getText().trim();
        String proposedValue = headerValueArea.getText();

        if (proposedName.isEmpty()) {
            JOptionPane.showMessageDialog(headerNameField,
                    "Enter a header name, for example User-Agent.",
                    EXTENSION_NAME,
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (containsInvalidHeaderNameCharacter(proposedName)) {
            JOptionPane.showMessageDialog(headerNameField,
                    "The header name contains spaces, a colon, or a line break. Enter only the header name, such as User-Agent.",
                    EXTENSION_NAME,
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (containsLineBreak(proposedValue)) {
            JOptionPane.showMessageDialog(headerNameField,
                    "The header value cannot contain a line break.",
                    EXTENSION_NAME,
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        activeHeaderName = proposedName;
        activeHeaderValue = proposedValue;
        removeHeader = removeHeaderCheckBox.isSelected();

        preferences.put(PREF_HEADER_NAME, activeHeaderName);
        preferences.put(PREF_HEADER_VALUE, activeHeaderValue);
        preferences.putBoolean(PREF_REMOVE, removeHeader);

        refreshUiState();
        logStatus("Rule saved");
    }

    private void loadPreferences() {
        modifierEnabled = preferences.getBoolean(PREF_ENABLED, true);
        activeHeaderName = preferences.get(PREF_HEADER_NAME, "User-Agent");
        activeHeaderValue = preferences.get(PREF_HEADER_VALUE, "HackerOne");
        removeHeader = preferences.getBoolean(PREF_REMOVE, false);
    }

    private void refreshUiState() {
        if (masterToggle != null) {
            masterToggle.setSelected(modifierEnabled);
            masterToggle.setText(modifierEnabled
                    ? "ON — modifying all outbound requests"
                    : "OFF — requests pass unchanged");
        }

        if (statusLabel != null) {
            String operation = removeHeader
                    ? "Removing: " + activeHeaderName
                    : "Setting: " + activeHeaderName + " = " + activeHeaderValue;
            statusLabel.setText(modifierEnabled ? operation : "Modifier disabled");
        }

        if (headerValueArea != null && removeHeaderCheckBox != null) {
            headerValueArea.setEnabled(!removeHeaderCheckBox.isSelected());
        }
    }

    private void refreshCounterLabel() {
        if (counterLabel != null) {
            counterLabel.setText("Requests changed since load: " + modifiedRequestCount.get());
        }
    }

    private void logStatus(String reason) {
        if (api != null) {
            api.logging().logToOutput(reason + " — "
                    + (modifierEnabled ? "ON" : "OFF") + "; "
                    + (removeHeader ? "remove " : "set ") + activeHeaderName);
        }
    }

    private static boolean containsInvalidHeaderNameCharacter(String value) {
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (Character.isWhitespace(c) || c == ':' || c == '\r' || c == '\n') {
                return true;
            }
        }
        return false;
    }

    private static boolean containsLineBreak(String value) {
        return value.indexOf('\r') >= 0 || value.indexOf('\n') >= 0;
    }
}
