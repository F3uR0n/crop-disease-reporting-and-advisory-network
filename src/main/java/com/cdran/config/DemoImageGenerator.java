package com.cdran.config;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Draws simple illustrated leaf photos for demo cases, so the demo needs no binary image files in Git.
 * Each symptom style looks different (spots, blight patches, yellowing, powder, curl, holes, wilt).
 * Output is deterministic per seed, 800x600 JPEG (above the 400 px minimum width rule).
 */
final class DemoImageGenerator {

    static final int WIDTH = 800;
    static final int HEIGHT = 600;

    enum Style { SPOTS, BLIGHT, YELLOWING, POWDER, CURL, HOLES, WILT, SOIL }

    private DemoImageGenerator() {
    }

    static void writeJpeg(Path target, Style style, long seed) throws IOException {
        BufferedImage img = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Random rnd = new Random(seed);

        // Background: soil for the "wrong photo" demo case, field greenery otherwise
        if (style == Style.SOIL) {
            g.setPaint(new GradientPaint(0, 0, new Color(121, 85, 58), 0, HEIGHT, new Color(84, 58, 40)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            for (int i = 0; i < 900; i++) {
                g.setColor(new Color(60 + rnd.nextInt(80), 40 + rnd.nextInt(50), 25 + rnd.nextInt(30)));
                int s = 2 + rnd.nextInt(6);
                g.fillOval(rnd.nextInt(WIDTH), rnd.nextInt(HEIGHT), s, s);
            }
            label(g);
            g.dispose();
            save(img, target);
            return;
        }
        g.setPaint(new GradientPaint(0, 0, new Color(96, 132, 78), 0, HEIGHT, new Color(58, 86, 50)));
        g.fillRect(0, 0, WIDTH, HEIGHT);
        for (int i = 0; i < 40; i++) {
            g.setColor(new Color(70 + rnd.nextInt(40), 110 + rnd.nextInt(40), 60 + rnd.nextInt(30), 90));
            int w = 30 + rnd.nextInt(80);
            g.fill(new Ellipse2D.Double(rnd.nextInt(WIDTH), rnd.nextInt(HEIGHT), w, w / 3.0));
        }

        // The leaf
        Path2D leaf = leafShape(style == Style.CURL, style == Style.WILT);
        Color leafColor = style == Style.WILT ? new Color(92, 120, 52) : new Color(56, 142, 60);
        g.setColor(leafColor);
        g.fill(leaf);
        if (style == Style.YELLOWING || style == Style.CURL) {
            g.setClip(leaf);
            g.setPaint(new GradientPaint(150, 300, new Color(0, 0, 0, 0), 690, 300, new Color(214, 196, 60, 230)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            g.setClip(null);
        }
        // Midrib, veins and disease marks are all clipped to the leaf outline
        g.setClip(leaf);
        g.setColor(new Color(200, 230, 170));
        g.setStroke(new BasicStroke(4f));
        g.drawLine(110, 300, 700, 300);
        g.setStroke(new BasicStroke(2f));
        for (int x = 170; x < 660; x += 55) {
            g.drawLine(x, 300, x + 70, 300 - (style == Style.WILT ? 90 : 130));
            g.drawLine(x, 300, x + 70, 300 + (style == Style.WILT ? 90 : 130));
        }

        // Disease marks
        switch (style) {
            case SPOTS -> {
                for (int i = 0; i < 26; i++) {
                    int w = 14 + rnd.nextInt(26);
                    int x = 150 + rnd.nextInt(520);
                    int y = 190 + rnd.nextInt(220);
                    g.setColor(new Color(225, 210, 120, 160));
                    g.fill(new Ellipse2D.Double(x - 4, y - 3, w * 1.8 + 8, w + 6));
                    g.setColor(new Color(110 + rnd.nextInt(40), 75, 45));
                    g.fill(new Ellipse2D.Double(x, y, w * 1.8, w));
                    g.setColor(new Color(150, 150, 140));
                    g.fill(new Ellipse2D.Double(x + w * 0.5, y + w * 0.3, w * 0.8, w * 0.4));
                }
            }
            case BLIGHT -> {
                for (int i = 0; i < 6; i++) {
                    int w = 80 + rnd.nextInt(90);
                    g.setColor(new Color(55, 50, 35, 210));
                    g.fill(new Ellipse2D.Double(140 + rnd.nextInt(470), 180 + rnd.nextInt(170), w, w * 0.8));
                }
            }
            case POWDER -> {
                for (int i = 0; i < 1400; i++) {
                    g.setColor(new Color(245, 245, 240, 70 + rnd.nextInt(120)));
                    int s = 3 + rnd.nextInt(9);
                    int cx = 220 + rnd.nextInt(3) * 160;
                    g.fillOval(cx + (int) (rnd.nextGaussian() * 70), 300 + (int) (rnd.nextGaussian() * 60), s, s);
                }
            }
            case HOLES -> {
                g.setColor(new Color(64, 92, 54));
                for (int i = 0; i < 14; i++) {
                    int w = 12 + rnd.nextInt(28);
                    g.fill(new Ellipse2D.Double(150 + rnd.nextInt(520), 190 + rnd.nextInt(220), w, w * 0.8));
                }
            }
            case YELLOWING, CURL -> {
                for (int i = 0; i < 10; i++) {
                    g.setColor(new Color(170, 140, 40, 120));
                    g.fill(new Ellipse2D.Double(420 + rnd.nextInt(250), 220 + rnd.nextInt(160), 40, 18));
                }
            }
            case WILT -> {
                g.setColor(new Color(120, 90, 40, 150));
                g.fill(new Ellipse2D.Double(520, 230, 200, 140));
            }
            default -> {
            }
        }
        g.setClip(null);
        g.setColor(new Color(30, 60, 30));
        g.setStroke(new BasicStroke(2.5f));
        g.draw(leaf);
        label(g);
        g.dispose();
        save(img, target);
    }

    private static Path2D leafShape(boolean curled, boolean drooping) {
        Path2D p = new Path2D.Double();
        double sag = drooping ? 70 : 0;
        p.moveTo(100, 300);
        p.curveTo(260, curled ? 150 : 110, 520, curled ? 140 + sag : 120 + sag, 720, 300 + sag);
        p.curveTo(520, curled ? 420 + sag : 480 + sag, 260, curled ? 450 : 490, 100, 300);
        p.closePath();
        return p;
    }

    private static void label(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, HEIGHT - 34, 190, 34);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));
        g.drawString("DEMO PHOTO", 14, HEIGHT - 12);
    }

    private static void save(BufferedImage img, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        if (!ImageIO.write(img, "jpg", target.toFile())) {
            throw new IOException("No JPEG writer available");
        }
    }
}
