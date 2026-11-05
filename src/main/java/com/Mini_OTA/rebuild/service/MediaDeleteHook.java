package com.Mini_OTA.rebuild.service;

import com.Mini_OTA.rebuild.domain.MediaAsset;
import com.Mini_OTA.rebuild.util.constant.MediaOwnerType;

import java.util.List;

// Điểm cắm cho module khác tham gia quyết định xoá ảnh (dependency inversion:
// media định nghĩa hợp đồng, module khác — vd. tour — implement), để
// MediaService không phải biết gì về hotspot/tour.
public interface MediaDeleteHook {

    // Lý do CHẶN xoá 1 ảnh (mỗi phần tử là 1 dòng mô tả đọc được). Rỗng = không
    // chặn. Chỉ được gọi khi xoá KHÔNG kèm cascade.
    List<String> findBlockers(MediaAsset asset);

    // Gọi ngay sau khi dòng media đã bị xoá khỏi DB (cùng transaction) — nơi để
    // dọn dẹp/chỉnh lại dữ liệu phụ thuộc.
    void onDeleted(MediaAsset asset);

    // Như findBlockers nhưng cho việc xoá TOÀN BỘ ảnh của một chủ (xoá phòng): chỉ
    // tính phụ thuộc đến từ BÊN NGOÀI chủ đó. Phụ thuộc giữa chính các ảnh của chủ
    // này không tính vì chúng biến mất cùng nhau. Không có onDeleted tương ứng —
    // cả phạm vi của chủ bị xoá nên không còn gì để chỉnh lại.
    List<String> findOwnerBlockers(MediaOwnerType ownerType, Long ownerId);
}
