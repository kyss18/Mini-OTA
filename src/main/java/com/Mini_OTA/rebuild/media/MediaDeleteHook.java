package com.Mini_OTA.rebuild.media;

import java.util.List;

// Điểm cắm cho module khác tham gia quyết định xoá 1 ảnh (dependency
// inversion: media định nghĩa hợp đồng, module khác — vd. tour — implement),
// để MediaService không phải biết gì về hotspot/tour.
public interface MediaDeleteHook {

    // Lý do CHẶN xoá (mỗi phần tử là 1 dòng mô tả đọc được). Rỗng = không chặn.
    // Chỉ được gọi khi xoá KHÔNG kèm cascade.
    List<String> findBlockers(MediaAsset asset);

    // Gọi ngay sau khi dòng media đã bị xoá khỏi DB (cùng transaction) — nơi để
    // dọn dẹp/chỉnh lại dữ liệu phụ thuộc.
    void onDeleted(MediaAsset asset);
}
