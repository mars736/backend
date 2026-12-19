package edu.t43.util;

import edu.t43.exception.BusinessException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Component
public class Photos {
    private final Path draftDirectory;
    private final Path publicDirectory;

    public Photos(@Value("${app.upload-dir}") String path) throws IOException {
        Path directory = Path.of(path).toAbsolutePath().normalize();
        draftDirectory = Files.createDirectories(directory.resolve("drafts"));
        publicDirectory = Files.createDirectories(directory.resolve("public"));
    }

    public Path getPublicDirectory() {
        return publicDirectory;
    }

    public String save(MultipartFile image) {
        if (image == null || image.isEmpty()) return null;
        if (image.getSize() > 5 * 1024 * 1024) throw new BusinessException(400, "图片不能超过 5 MB");
        String format;
        if ("image/png".equals(image.getContentType())) format = "png";
        else if ("image/jpeg".equals(image.getContentType())) format = "jpg";
        else throw new BusinessException(400, "请选择 JPG 或 PNG 照片");

        String name = UUID.randomUUID() + "." + format;
        Path destination = draftDirectory.resolve(name);
        try {
            BufferedImage original = ImageIO.read(image.getInputStream());
            if (original == null) throw new BusinessException(400, "无法读取图片");
            BufferedImage picture = original;
            if ("jpg".equals(format)) {
                picture = new BufferedImage(original.getWidth(), original.getHeight(), BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D graphics = picture.createGraphics();
                graphics.drawImage(original, 0, 0, null);
                graphics.dispose();
            }
            if (!ImageIO.write(picture, format, destination.toFile())) throw new IOException("Image writer unavailable");
            return "/images/" + name;
        } catch (IOException e) {
            removeDraft("/images/" + name);
            throw new BusinessException(400, "无法保存照片，请检查格式后重试");
        }
    }

    public void publish(String url) {
        if (url == null) return;
        try {
            Files.copy(draftDirectory.resolve(name(url)), publicDirectory.resolve(name(url)),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BusinessException(500, "照片发布失败");
        }
    }

    public void removeDraft(String url) {
        remove(draftDirectory, url);
    }

    public void removePublished(String url) {
        remove(publicDirectory, url);
    }

    private String name(String url) {
        return Path.of(url).getFileName().toString();
    }

    private void remove(Path directory, String url) {
        if (url == null) return;
        try {
            Files.deleteIfExists(directory.resolve(name(url)));
        } catch (IOException e) {
            // 文件清理失败不影响已提交的业务记录。
        }
    }
}
