package DuelCode_backend.service;

import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/**
 * Stores validated profile images under a configurable local directory.
 * Files are never served from the uploaded original filename; generated UUID
 * names are used and only managed paths can be deleted.
 */
@Service
public class ProfileImageService {

    private static final Logger log = LoggerFactory.getLogger(ProfileImageService.class);

    @Value("${app.profile-image.dir:uploads/profile-images}")
    private String uploadDir;

    @Value("${app.profile-image.max-bytes:10485760}")
    private long maxBytes;

    @Value("${app.profile-image.public-path:/uploads/profile-images}")
    private String publicPath;

    private final UserRepository userRepository;

    public ProfileImageService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public long getMaxBytes() {
        return maxBytes;
    }

    public String getPublicPath() {
        return publicPath;
    }

    public Path getStorageDirectory() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public UserDTO updateAvatar(String email, MultipartFile file) {
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        String storedUrl = storeValidatedImage(file);
        String oldUrl = user.getProfilePicture();
        user.setProfilePicture(storedUrl);
        User saved = userRepository.save(user);
        deleteManagedFile(oldUrl);
        return UserDTO.from(saved);
    }

    @Transactional
    public UserDTO removeAvatar(String email) {
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
        String oldUrl = user.getProfilePicture();
        user.setProfilePicture(null);
        User saved = userRepository.save(user);
        deleteManagedFile(oldUrl);
        return UserDTO.from(saved);
    }

    /** Validates and writes the file; returns its public URL path. */
    public String storeValidatedImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidRequestException("Please select an image file to upload.");
        }
        if (file.getSize() > maxBytes) {
            throw new InvalidRequestException("Profile image must not exceed 10 MB.");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new InvalidRequestException("Could not read the uploaded image.");
        }
        if (bytes.length == 0) {
            throw new InvalidRequestException("Please select an image file to upload.");
        }
        if (bytes.length > maxBytes) {
            throw new InvalidRequestException("Profile image must not exceed 10 MB.");
        }

        String ext = detectAndValidateFormat(bytes);
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = getStorageDirectory();
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(filename).normalize();
            if (!target.startsWith(dir)) {
                throw new InvalidRequestException("Invalid upload path.");
            }
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException e) {
            log.error("Profile image write failed: {}", e.getClass().getSimpleName());
            throw new InvalidRequestException("Image upload failed. Please try again.");
        }
        return publicPath + "/" + filename;
    }

    /** Returns jpg/png/webp after checking magic bytes and image structure. */
    private String detectAndValidateFormat(byte[] bytes) {
        if (isJpeg(bytes)) {
            validateDecodable(bytes, "jpg");
            return "jpg";
        }
        if (isPng(bytes)) {
            validateDecodable(bytes, "png");
            return "png";
        }
        if (isWebp(bytes)) {
            return "webp";
        }
        throw new InvalidRequestException("Unsupported image format. Use JPG, PNG, or WebP.");
    }

    private void validateDecodable(byte[] bytes, String label) {
        try {
            BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
            if (image == null || image.getWidth() <= 0 || image.getHeight() <= 0) {
                throw new InvalidRequestException("The image file is invalid or corrupted.");
            }
        } catch (InvalidRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidRequestException("The image file is invalid or corrupted.");
        }
    }

    private boolean isJpeg(byte[] b) {
        return b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private boolean isPng(byte[] b) {
        if (b.length < 8) return false;
        int[] sig = {0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        for (int i = 0; i < sig.length; i++) {
            if ((b[i] & 0xFF) != sig[i]) return false;
        }
        return true;
    }

    private boolean isWebp(byte[] b) {
        if (b.length < 12) return false;
        return b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
            && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P'
            && fileSizeFieldValid(b);
    }

    private boolean fileSizeFieldValid(byte[] b) {
        long riffSize = (b[4] & 0xFFL) | ((b[5] & 0xFFL) << 8) | ((b[6] & 0xFFL) << 16) | ((b[7] & 0xFFL) << 24);
        return riffSize >= 4 && riffSize + 8 <= b.length + 1;
    }

    public void deleteManagedFile(String publicUrl) {
        if (publicUrl == null || !publicUrl.startsWith(publicPath + "/")) {
            return;
        }
        String filename = publicUrl.substring(publicPath.length() + 1);
        if (filename.isEmpty() || filename.contains("/") || filename.contains("\\") || filename.contains("..")) {
            return;
        }
        try {
            Path dir = getStorageDirectory();
            Path target = dir.resolve(filename).normalize();
            if (target.startsWith(dir) && Files.isRegularFile(target)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException e) {
            log.warn("Could not delete old profile image: {}", e.getClass().getSimpleName());
        }
    }
}
