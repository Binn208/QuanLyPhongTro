package com.example.duanqlpt.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

// Dich vu dung chung de luu anh nguoi dung tai len (anh yeu cau bao tri, anh sau khi sua,
// anh bill/chung tu chuyen khoan...) ra thu muc ngoai classpath (app.upload-dir) va tra ve
// duong dan URL cong khai (/uploads/...). Dung chung cho moi noi can upload anh trong ung dung.
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    @Value("${app.upload-dir:uploads}")
    private String baseUploadDir;

    // Luu anh (neu co) vao thu muc con "subDir" ben trong app.upload-dir.
    // Tra ve duong dan URL cong khai (vi du: /uploads/bills/xxx.jpg) hoac null neu khong co file / file rong.
    // Nem loi neu file khong phai dinh dang anh hop le.
    public String storeImage(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getContentType() == null || !ALLOWED_IMAGE_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("Chỉ chấp nhận file ảnh (JPEG, PNG, WEBP, GIF).");
        }
        try {
            Path dir = Paths.get(baseUploadDir, subDir);
            Files.createDirectories(dir);

            String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
            String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
            String filename = UUID.randomUUID() + ext;

            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

            return "/uploads/" + subDir + "/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Không thể lưu ảnh đính kèm, vui lòng thử lại.", e);
        }
    }
}
