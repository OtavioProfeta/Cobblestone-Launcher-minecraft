import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.awt.Desktop;

/**
 * Main UI class — purely presentation logic.
 * All launch logic lives in GameLauncher; config persistence in LaunchConfig;
 * version/library analysis in VersionAnalyzer.
 */
public class MinecraftLauncher extends JFrame {

    // ==========================================
    // RESOURCES
    // ==========================================
    private static final String BACKGROUND_RESOURCE = "resource/texturas/bloco_tijolos_escura.png";
    private static final String LOGO_RESOURCE       = "resource/texturas/logo.png";
    private static final String ICON_RESOURCE       = "resource/images/icon_%1$dx%1$d.png";
    private static final int[]  ICON_SIZES          = {16, 24, 32, 48, 64, 128, 256};
    private static final String FONT_RESOURCE       = "resource/fonts/Minecraft.otf";
    private static final String FONT_BOLD_RESOURCE       = "resource/fonts/Minecraft-Bold.otf";

    // ==========================================
    // FONTS Minecraft
    // ==========================================
    private static Font minecraftFont;
    private static Font minecraftBoldFont;

    private static Font getMinecraftFont(float size) {
        if (minecraftFont == null) minecraftFont = loadFont(FONT_RESOURCE);
        return minecraftFont.deriveFont(size);
    }

    private static Font getMinecraftBoldFont(float size) {
        if (minecraftBoldFont == null) minecraftBoldFont = loadFont(FONT_BOLD_RESOURCE);
        return minecraftBoldFont.deriveFont(size);
    }

    private static Font loadFont(String resource) {
        try (InputStream in = MinecraftLauncher.class.getResourceAsStream(resource)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            return new Font("Monospaced", Font.BOLD, 12);
        }
    }

    // ==========================================
    // LAYOUT — in texture pixels, multiplied by the current scale (see PixelUI)
    // ==========================================
    private static final int PANEL_W   = 330, PANEL_H  = 182;
    private static final int LAUNCH_H  = 27,  LAUNCH_GAP = 6;
    private static final int CONTENT_H = PANEL_H + LAUNCH_GAP + LAUNCH_H;
    private static final int MIN_W     = 340, MIN_H    = 230; // smallest area that fits everything
    private static final int LABEL_X   = 13,  FIELD_X  = 150, FIELD_W = 167;
    private static final int ROW_Y     = 49,  ROW_STEP = 21,  ROW_H   = 17;
    private static final int BROWSE_W  = 21,  BROWSE_GAP = 4;

    // ==========================================
    // FORM WIDGETS
    // ==========================================
    private JTextField    txtUser, txtGameDir, txtRam, txtJavaExe;
    private PixelUI.Combo cboVersion;
    private PixelUI.ThemeButton btnTheme;
    private JPanel  formPanel;
    private JButton btnLaunch;
    private int     scale;

    private LaunchConfig config;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================
    public MinecraftLauncher() {
        config = LaunchConfig.load();
        PixelUI.setDark(config.isDarkTheme());
        setupWindow();
        buildUI();
        populateFields();
        refreshVersionList();
    }

    // ==========================================
    // WINDOW SETUP
    // ==========================================
    private void setupWindow() {
        setTitle("Cobblestone Launcher");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 560);
        setLocationRelativeTo(null);

        // Each size has its own drawing: the system picks the closest one
        java.util.List<Image> icons = new java.util.ArrayList<>();
        for (int size : ICON_SIZES) {
            URL iconUrl = getClass().getResource(String.format(ICON_RESOURCE, size));
            if (iconUrl != null) icons.add(new ImageIcon(iconUrl).getImage());
        }
        setIconImages(icons);
    }

    private void buildUI() {
        formPanel = createFormPanel();
        btnLaunch = new PixelUI.Button("JOGAR", "jogar");
        btnLaunch.addActionListener(e -> launchGame());

        JPanel background = createBackgroundPanel();
        background.add(formPanel);
        background.add(btnLaunch);
        setContentPane(background);

        addNotify(); // creates the native window so the frame insets are known
        Insets frame = getInsets();
        setMinimumSize(new Dimension(MIN_W + frame.left + frame.right,
                                     MIN_H + frame.top + frame.bottom));
    }

    /** Picks the largest integer scale that fits and centers the content. */
    private void layoutContent(int width, int height) {
        int newScale = Math.max(1, Math.min(width / MIN_W, height / MIN_H));
        if (newScale != scale) applyScale(newScale);

        int x = (width - PANEL_W * scale) / 2;
        int y = (height - CONTENT_H * scale) / 2;
        formPanel.setBounds(x, y, PANEL_W * scale, PANEL_H * scale);
        btnLaunch.setBounds(x, y + (PANEL_H + LAUNCH_GAP) * scale, PANEL_W * scale, LAUNCH_H * scale);
    }

    private void applyScale(int newScale) {
        scale = newScale;
        PixelUI.setScale(scale);

        // The fonts are drawn on a 9-pixel grid: multiples of 9 keep them sharp
        Font font = getMinecraftFont(9f * scale);
        for (Component c : formPanel.getComponents()) c.setFont(font);
        cboVersion.editorField().setFont(font);
        btnLaunch.setFont(getMinecraftBoldFont(9f * (scale * 3 / 2)));

        // Long paths: keep the end of the text (caret) in view after the resize
        SwingUtilities.invokeLater(() -> {
            for (JTextField f : new JTextField[]{txtUser, txtGameDir, txtRam, txtJavaExe}) {
                f.putClientProperty("caretWidth", scale);
                int caret = f.getCaretPosition();
                f.setCaretPosition(0);
                f.setCaretPosition(caret);
            }
        });
    }

    // ==========================================
    // THEME
    // ==========================================
    private void toggleTheme() {
        boolean dark = !PixelUI.isDark();
        PixelUI.setDark(dark);
        btnTheme.updateTheme();
        repaint();
        config.saveTheme(dark);
    }

    // ==========================================
    // FORM PANEL
    // ==========================================
    private JPanel createFormPanel() {
        JPanel panel = new PixelUI.Panel();
        panel.add(createLogo(), new Rectangle((PANEL_W - 150) / 2, 11, 150, 30));

        // Input fields
        txtUser    = new PixelUI.Field();
        txtGameDir = new PixelUI.Field();
        txtRam     = new PixelUI.Field();
        txtJavaExe = new PixelUI.Field();
        cboVersion = new PixelUI.Combo();

        // Refresh version list when game dir loses focus (manual edit)
        txtGameDir.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { refreshVersionList(); }
        });

        JButton btnDir     = createButton("...",   e -> browseDirectory(txtGameDir));
        JButton btnJava    = createButton("...",   e -> browseJavaFile(txtJavaExe));
        JButton btnOpenDir = createButton("Abrir", e -> openInstallDir());

        // label | field | [button]
        addRow(panel, "Nome de Usuário:",         txtUser,    null,    0);
        addRow(panel, "Versão do Jogo:",          cboVersion, null,    1);
        addRow(panel, "Diretório do Jogo:",       txtGameDir, btnDir,  2);
        addRow(panel, "Memória RAM (Ex: 4G):",    txtRam,     null,    3);
        addRow(panel, "Caminho do Java:",         txtJavaExe, btnJava, 4);
        addRow(panel, "Diretório de Instalação:", btnOpenDir, null,    5);

        btnTheme = new PixelUI.ThemeButton();
        btnTheme.addActionListener(e -> toggleTheme());
        panel.add(btnTheme, new Rectangle(FIELD_X + FIELD_W - ROW_H, 11, ROW_H, ROW_H));

        return panel;
    }

    /** Adds a label + widget + optional browse button as a single horizontal row. */
    private void addRow(JPanel panel, String label, Component widget, JButton button, int row) {
        int y = ROW_Y + row * ROW_STEP;
        int widgetW = button == null ? FIELD_W : FIELD_W - BROWSE_W - BROWSE_GAP;

        panel.add(new PixelUI.Label(label), new Rectangle(LABEL_X, y, FIELD_X - LABEL_X, ROW_H));
        panel.add(widget, new Rectangle(FIELD_X, y, widgetW, ROW_H));
        if (button != null) {
            panel.add(button, new Rectangle(FIELD_X + FIELD_W - BROWSE_W, y, BROWSE_W, ROW_H));
        }
    }

    // ==========================================
    // VERSION LIST
    // ==========================================
    private void refreshVersionList() {
        if (cboVersion == null || txtGameDir == null) return;

        String selected = getSelectedVersion(); // preserve current selection
        cboVersion.removeAllItems();

        File versionsDir = new File(LaunchConfig.resolveEnvVars(txtGameDir.getText()), "versions");
        if (versionsDir.exists()) {
            File[] dirs = versionsDir.listFiles(File::isDirectory);
            if (dirs != null) {
                for (File dir : dirs) {
                    // A valid Minecraft version folder always contains a same-name .json file
                    if (new File(dir, dir.getName() + ".json").exists()) {
                        cboVersion.addItem(dir.getName());
                    }
                }
            }
        }

        cboVersion.setSelectedItem(selected);
    }

    private String getSelectedVersion() {
        Object sel = cboVersion != null ? cboVersion.getSelectedItem() : null;
        return sel != null ? sel.toString().trim() : "";
    }

    // ==========================================
    // LAUNCH
    // ==========================================
    private void launchGame() {
        syncConfigFromUI();
        config.save();

        GameLauncher launcher = new GameLauncher(config);
        String result = launcher.launch();

        if (result == null) {
            System.exit(0);                 // game started successfully
        } else if (result.length() < 120) {
            showError(result, "Erro");
        } else {
            showLogDialog(result);          // long output → scrollable dialog
        }
    }

    /** Copies the current field values back into the config object. */
    private void syncConfigFromUI() {
        config.setUsername(txtUser.getText().trim());
        config.setVersion(getSelectedVersion());
        config.setGameDir(txtGameDir.getText().trim());
        config.setRam(txtRam.getText().trim());
        config.setJavaExe(txtJavaExe.getText().trim());
    }

    /** Populates the form fields from the loaded config. */
    private void populateFields() {
        txtUser.setText(config.getUsername());
        txtGameDir.setText(config.getGameDir());
        txtRam.setText(config.getRam());
        txtJavaExe.setText(config.getJavaExe());
        cboVersion.setSelectedItem(config.getVersion());
    }

    // ==========================================
    // UI COMPONENT FACTORIES
    // ==========================================
    private static final int BLOCK_SIZE = 32; // side of one background block, before scaling

    private Image backgroundImage;

    private JPanel createBackgroundPanel() {
        JPanel panel = new JPanel(null) {
            @Override
            public void doLayout() {
                layoutContent(getWidth(), getHeight());
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (backgroundImage == null) {
                    URL url = getClass().getResource(BACKGROUND_RESOURCE);
                    if (url != null) backgroundImage = new ImageIcon(url).getImage();
                }
                Graphics2D g2 = (Graphics2D) g;
                if (backgroundImage != null) {
                    // Repeats the block instead of stretching it, so the pixels stay sharp
                    g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
                    int block = BLOCK_SIZE * scale;
                    for (int y = 0; y < getHeight(); y += block) {
                        for (int x = 0; x < getWidth(); x += block) {
                            g2.drawImage(backgroundImage, x, y, block, block, this);
                        }
                    }
                } else {
                    g2.setColor(new Color(20, 20, 20));
                    g2.fillRect(0, 0, getWidth(), getHeight());
                }
            }
        };
        return panel;
    }

    private JComponent createLogo() {
        URL logoUrl = getClass().getResource(LOGO_RESOURCE);
        return logoUrl != null ? new PixelUI.Logo(logoUrl) : new PixelUI.Label("COBBLESTONE");
    }

    private JButton createButton(String text, java.awt.event.ActionListener action) {
        JButton btn = new PixelUI.Button(text, "botao");
        btn.addActionListener(action);
        return btn;
    }

    // ==========================================
    // FILE CHOOSERS
    // ==========================================
    private void openInstallDir() {
        String path = LaunchConfig.resolveEnvVars(txtGameDir.getText().trim());
        File dir = new File(path);
        if (!dir.isDirectory()) {
            showError("Diretório não encontrado:\n" + path, "Erro");
            return;
        }
        try {
            Desktop.getDesktop().open(dir);
        } catch (Exception e) {
            showError("Não foi possível abrir o diretório:\n" + e.getMessage(), "Erro");
        }
    }

    private void browseDirectory(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Selecione a pasta do jogo (.minecraft)");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        applyInitialDir(chooser, target.getText());
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
            refreshVersionList(); // auto-refresh after picking a new folder
        }
    }

    private void browseJavaFile(JTextField target) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Selecione o executável do Java ("
                + (LaunchConfig.IS_WINDOWS ? "javaw.exe" : "bin/java") + ")");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (LaunchConfig.IS_WINDOWS) {
            chooser.setFileFilter(new FileNameExtensionFilter("Executáveis (*.exe)", "exe"));
        }
        applyInitialDir(chooser, target.getText());
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            target.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void applyInitialDir(JFileChooser chooser, String path) {
        if (path == null || path.isEmpty()) return;
        File f = new File(LaunchConfig.resolveEnvVars(path));
        chooser.setCurrentDirectory(f.isDirectory() ? f : f.getParentFile());
    }

    // ==========================================
    // DIALOGS
    // ==========================================
    private void showError(String message, String title) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showLogDialog(String logText) {
        JTextArea area = new JTextArea(logText);
        area.setEditable(false);
        area.setForeground(new Color(255, 100, 100));
        area.setBackground(new Color(30, 30, 30));
        area.setFont(new Font("Consolas", Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(area);
        scroll.setPreferredSize(new Dimension(700, 400));
        JOptionPane.showMessageDialog(this, scroll,
                "Erro na Inicialização do Minecraft", JOptionPane.ERROR_MESSAGE);
    }

    // ==========================================
    // ENTRY POINT
    // ==========================================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MinecraftLauncher().setVisible(true));
    }
}
