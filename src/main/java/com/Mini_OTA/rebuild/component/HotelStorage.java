package com.Mini_OTA.rebuild.component;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@Component
public class HotelStorage {
    private final Path root;

    public HotelStorage(

            @Value("${app.storage.hotel-root}")
            String root

    ) throws IOException {

        this.root = Paths.get(root);

        Files.createDirectories(this.root);

    }

    public Path hotel(Long hotelId) {

        return root.resolve(hotelId.toString());

    }

//    public Path room(Long hotelId, Long roomId) {
//
//        return hotel(hotelId)
//
//                .resolve("rooms")
//
//                .resolve(roomId.toString());
//
//    }
}
