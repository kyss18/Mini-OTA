package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;

import java.util.List;

public interface MediaDeleteHook {

    List<String> findBlockers(MediaAsset asset);

    void onDeleted(MediaAsset asset);

    List<String> findOwnerBlockers(MediaOwnerType ownerType, Long ownerId);
}
