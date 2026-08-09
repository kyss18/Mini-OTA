package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;

@Service
public class FileService {
    private final HotelStorage hotelStorage;
    public FileService(HotelStorage hotelStorage) {
        this.hotelStorage = hotelStorage;
    }
    public void upload_HotelImg(MultipartFile file,Long hotelId) throws IOException {
        Path path=hotelStorage.hotel(hotelId);
        Files.createDirectories(path);

        String fileName = file.getOriginalFilename();
        String extension = fileName.substring(fileName.lastIndexOf("."));
        String destinationfile="thumbnail"+extension;
        Path destination=path.resolve(destinationfile);
        file.transferTo(destination);
    }
    public void delete_HotelImg(Long hotelId) throws IOException {
        Path path=hotelStorage.hotel(hotelId);
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(path, "thumbnail.*")) {

            for (Path file : stream) {

                Files.deleteIfExists(file);

            }

        }
    }
    public ResponseEntity<Resource> get_HotelImg(Long hotelId) {
        Path path=hotelStorage.hotel(hotelId);
        Path thumbnail = null;
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(path, "thumbnail.*")) {
            Iterator<Path> iterator = stream.iterator();
            if (iterator.hasNext()) {
                thumbnail = iterator.next();
            }
            Resource resource = new FileSystemResource(thumbnail);
            String contentType = Files.probeContentType(thumbnail);
            return ResponseEntity.ok()

                    .contentType(MediaType.parseMediaType(contentType))

                    .body(resource);

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
