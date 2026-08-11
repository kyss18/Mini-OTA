package com.Mini_OTA.rebuild.component;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class RoomStorage {
    private final Path root;

    public RoomStorage(

            @Value("${app.storage.hotel-root}")
            String root

    ) throws IOException {


        this.root = Paths.get(root);

        Files.createDirectories(this.root);
    }
    public Path room(Long hotelId,Long roomId) {
        Path room_folder= root.resolve(hotelId.toString()).resolve("rooms");
        return room_folder.resolve(roomId.toString());

    }
}
