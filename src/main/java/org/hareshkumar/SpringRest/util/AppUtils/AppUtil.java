package org.hareshkumar.SpringRest.util.AppUtils;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths; 

import javax.imageio.ImageIO;

import org.imgscalr.Scalr;
import org.springframework.core.io.FileSystemResource; 
import org.springframework.core.io.Resource; 
import org.springframework.web.multipart.MultipartFile;

public class AppUtil {
    
    // Updated to standard Java camelCase
    public static String getPhotoUploadPath(String fileName, String folder_name, long album_id) throws IOException {
        String path = "src\\main\\resources\\static\\uploads\\" + album_id + "\\" + folder_name;
        Files.createDirectories(Paths.get(path));
        return new File(path).getAbsolutePath() + "\\" + fileName; 
    }
    
    public static BufferedImage getThumbnail(MultipartFile originalFile, Integer width) throws IOException {
        BufferedImage img = ImageIO.read(originalFile.getInputStream());
        
        // UPGRADE: Prevent crash if the file is not a valid image
        if (img == null) {
            throw new IllegalArgumentException("The uploaded file is not a valid image format supported by ImageIO.");
        }
        
        return Scalr.resize(img, Scalr.Method.AUTOMATIC, Scalr.Mode.AUTOMATIC, width, Scalr.OP_ANTIALIAS);
    }

    public static Resource getFileAsResource(long album_id, String folder_name, String file_name) throws IOException {
        String location = "src\\main\\resources\\static\\uploads\\" + album_id + "\\" + folder_name + "\\" + file_name;
        File file = new File(location);
        if (file.exists()) {
            return new FileSystemResource(file);
        } else {
            return null;
        }
    }
    
    // Updated to standard Java camelCase
    public static boolean deletePhotoFromPath(String path) { 
        File file = new File(path);
        if(file.exists()){
            return file.delete();
        }
        return false;
    }
}