package dev.frerot.moneylog.view.component;

import java.awt.Image;
import java.awt.Taskbar;
import java.awt.image.BaseMultiResolutionImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.JFrame;

public final class LogoMark {

    private static final int[] SIZES = { 16, 32, 48, 64, 128, 256, 512 };

    private static List<Image> images;
    private static Image image;

    private LogoMark() {
    }

    public static synchronized List<Image> images() {
        if (images == null) {
            List<Image> loaded = new ArrayList<>();
            for (int size : SIZES) {
                loaded.add(load("/images/logo-" + size + ".png"));
            }
            images = List.copyOf(loaded);
        }
        return images;
    }

    public static synchronized Image image() {
        if (image == null) {
            image = new BaseMultiResolutionImage(images().toArray(new Image[0]));
        }
        return image;
    }

    public static void applyTo(JFrame frame) {
        frame.setIconImages(images());
    }

    public static void installAppIcon() {
        if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
            List<Image> all = images();
            Taskbar.getTaskbar().setIconImage(all.get(all.size() - 1));
        }
    }

    private static Image load(String path) {
        try (InputStream in = LogoMark.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource " + path);
            }
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
