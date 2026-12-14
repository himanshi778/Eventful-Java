package com.addonshareware.eventful.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.*;
import java.util.Set;
import java.util.UUID;

@Service
public class UploadService {
    private static final Set<String> ALLOWED=Set.of(".png", ".jpg", ".jpeg", ".webp", ".gif");
    @Value("${app.upload-dir:./uploads}") private String uploadDir;
    public String save(MultipartFile file) throws IOException {
        if (file==null || file.isEmpty()) return null;
        String original=file.getOriginalFilename()==null?"":file.getOriginalFilename();
        String ext=original.lastIndexOf('.')>=0?original.substring(original.lastIndexOf('.')).toLowerCase():"";
        if (!ALLOWED.contains(ext)) throw new IllegalArgumentException("Use a PNG, JPG, WEBP, or GIF image.");
        if (file.getSize()>8L*1024*1024) throw new IllegalArgumentException("Image must be 8 MB or smaller.");
        Path dir=Path.of(uploadDir).toAbsolutePath().normalize(); Files.createDirectories(dir);
        String name= UUID.randomUUID()+ext; Files.copy(file.getInputStream(),dir.resolve(name),StandardCopyOption.REPLACE_EXISTING);
        return "/uploads/"+name;
    }
}
