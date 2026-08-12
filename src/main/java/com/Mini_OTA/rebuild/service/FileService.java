package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.component.HotelStorage;
import com.Mini_OTA.rebuild.component.RoomStorage;
import com.Mini_OTA.rebuild.domain.Room;
import jakarta.transaction.Transactional;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class FileService {
    private final HotelStorage hotelStorage;
    private final RoomStorage roomStorage;

    public FileService(HotelStorage hotelStorage, RoomStorage roomStorage) {
        this.hotelStorage = hotelStorage;
        this.roomStorage = roomStorage;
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
    public void delete_roomThumbnail(Long hotelId,Long roomId) throws IOException {
        Path path=roomStorage.room(hotelId,roomId);
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(path, "thumbnail.*")) {

            for (Path file : stream) {

                Files.deleteIfExists(file);

            }

        }
    }
    @Transactional
    public void delete_room(Long hotelId,Long roomid) throws Exception{
        Path path=this.roomStorage.room(hotelId,roomid);
        if (!Files.exists(path)) {

            return;

        }
//printf path
        try (Stream<Path> paths = Files.walk(path)) {

            paths
//sort file trees
                    .sorted(Comparator.reverseOrder())

                    .forEach(file -> {

                        try {

                            Files.delete(file);

                        } catch (IOException e) {

                            throw new RuntimeException(e);

                        }

                    });

        }
    }
    public void delete_hotel(Long hotelId) throws IOException{
        Path path=hotelStorage.hotel(hotelId);
        if (!Files.exists(path)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(path)) {
            paths.sorted(Comparator.reverseOrder()).forEach(file -> {
                try {
                    Files.delete(file);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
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
    public ResponseEntity<Resource> get_RoomImg_Thumbnail(Long hotelId,Long roomId) {
        Path path_hotel=hotelStorage.hotel(hotelId);
        Path path_room=path_hotel.resolve("rooms").resolve(roomId.toString());
        Path thumbnail = null;
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(path_room, "thumbnail.*")) {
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
    public void upload_room_ThumbImg(MultipartFile file,Long hotelId,Long roomId) throws IOException{
        Path root=this.roomStorage.room(hotelId,roomId);
        Files.createDirectories(root);

        String fileName = file.getOriginalFilename();
        String extension = fileName.substring(fileName.lastIndexOf("."));
        String destinationfile="thumbnail"+extension;
        Path destination=root.resolve(destinationfile);
        file.transferTo(destination);
    }
    public String upload_room_Img(Long imageId,MultipartFile file, Room room) throws IOException{
        Long hotelId=room.getHotel().getId();
        Long roomId=room.getId();
        Path root=this.roomStorage.room(
                hotelId,roomId).resolve("images");
        Files.createDirectories(root);
            try {
                String fileName = file.getOriginalFilename();
                String extension = fileName.substring(fileName.lastIndexOf("."));
                String destinationfile= imageId.toString()+extension;
                Path destination=root.resolve(destinationfile);
                file.transferTo(destination);
            } catch (IOException e) {
                throw new RuntimeException(e);
            };
            return "/api/v1/rooms/"+roomId+"/images/"+imageId;
//        String fileName = file.getOriginalFilename();
//        String extension = fileName.substring(fileName.lastIndexOf("."));
//        String destinationfile="thumbnail"+extension;
//        Path destination=root.resolve(destinationfile);
//        file.transferTo(destination);
    }
    public ResponseEntity<Resource> get_roomImg (Long hotelId, Long roomId, Long imageId){
        Path root=this.roomStorage.room(hotelId,roomId).resolve("images");
        Path thumbnail = null;
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(root, imageId.toString()+".*")) {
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
    public void delete_room_image(Long hotelId,Long roomId,Long imageId) throws IOException{
        Path root=this.roomStorage.room(hotelId,roomId).resolve("images");
        try (DirectoryStream<Path> stream =

                     Files.newDirectoryStream(root, imageId + ".*")) {

            Iterator<Path> iterator = stream.iterator();

            if (iterator.hasNext()) {

                Path image = iterator.next();
                Files.delete(image);
            }

        }
        //Path thumbnail = root.resolve(imageId.toString()+".*");

    }
}



