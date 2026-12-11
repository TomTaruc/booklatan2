package sqa;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import javax.swing.*;

class Screen {
    static <T> T edt(Callable<T> operation) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            return operation.call();
        }
        FutureTask<T> task = new FutureTask<>(operation);
        SwingUtilities.invokeLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    static void later(Runnable action) {
        SwingUtilities.invokeLater(action);
    }

    static <T> T until(Callable<T> find, String description) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(12);
        do {
            T result = edt(find);
            if (result != null) {
                return result;
            }
            Thread.sleep(70);
        } while (System.nanoTime() < end);
        throw new AssertionError("Timed out waiting for " + description);
    }

    static <T extends Component> List<T> all(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (type.isInstance(c) && c.isShowing()) {
                found.add(type.cast(c));
            }
            if (c instanceof Container parent) {
                found.addAll(all(parent, type));
            }
        }
        return found;
    }

    static <T extends Component> T visible(Class<T> type, Predicate<T> match) throws Exception {
        return until(() -> {
            for (Window w : Window.getWindows()) {
                if (w.isShowing()) {
                    if (type.isInstance(w) && match.test(type.cast(w))) {
                        return type.cast(w);
                    }
                    for (T c : all(w, type)) {
                        if (match.test(c)) {
                            return c;
                        }
                    }
                }
            }
            return null;
        }, type.getSimpleName());
    }

    static JDialog dialogWithMessage(String textFragment) throws Exception {
        return visible(JDialog.class, d -> {
            for (JLabel label : all(d, JLabel.class)) {
                if (label.getText() != null && label.getText().contains(textFragment)) {
                    return true;
                }
            }
            return false;
        });
    }

    static JButton button(String label) throws Exception {
        JButton b = visible(JButton.class, btn -> label.equals(btn.getText()) && btn.isEnabled());
        edt(() -> {
            Window w = SwingUtilities.getWindowAncestor(b);
            if (w != null) {
                w.toFront();
            }
            return true;
        });
        return b;
    }

    static void press(String label) throws Exception {
        JButton b = button(label);
        boolean isPopupOption = edt(() -> SwingUtilities.getAncestorOfClass(JOptionPane.class, b) != null);
        Window owner = edt(() -> SwingUtilities.getWindowAncestor(b));
        later(b::doClick);
        if (isPopupOption && owner != null) {
            until(() -> !owner.isShowing() || !b.isShowing() ? true : null, "modal close after " + label);
        } else {
            edt(() -> true);
        }
    }

    static void close() throws Exception {
        edt(() -> {
            for (Window w : Window.getWindows()) {
                w.dispose();
            }
            return true;
        });
    }

    static void captureWindow(Window w, File out) throws Exception {
        out.getParentFile().mkdirs();
        edt(() -> {
            BufferedImage img = new BufferedImage(Math.max(1, w.getWidth()), Math.max(1, w.getHeight()), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            w.paint(g);
            g.dispose();
            ImageIO.write(img, "png", out);
            return true;
        });
    }
}
