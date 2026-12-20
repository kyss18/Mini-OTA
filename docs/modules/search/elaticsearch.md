write document in HotelDocuments.java make the field u can use static func to prevent new object
after req create hotels when create hotels and saving in mql done after commit 
use HotelDocuments doc = HotelDocument.from(saved) (this from mysql)
using this to push event
eventPublisher.publishEvent(doc)  
return saved 
Client
  │ POST /api/hotels  (hoặc PUT /api/hotels/{id})
  ▼
HotelController
  │ hotelService.create(req)
  ▼
HotelService.create()                         @Transactional
  │ 1. saved = hotelRepository.save(hotel)    → ghi MySQL (chưa commit)
  │ 2. doc = HotelDocument.from(saved)        → Hotel → HotelDocument
  │ 3. eventPublisher.publishEvent(doc)       → Spring GIỮ sự kiện lại
  │ 4. return saved
  ▼
Spring commit transaction
  │
  ├── ❌ rollback → bỏ sự kiện, ES không bị ảnh hưởng
  │
  └── ✅ commit OK
        │
        ├──► Client nhận kết quả ngay
        │
        └──► HotelSearchSyncListener.onSaved(doc)   @Async + AFTER_COMMIT (chạy nền)
               │ hotelSearchRepository.save(doc)
               ▼
            Elasticsearch: index "hotels"
               ├── ✅ log "[ES] Da index hotel X"
               └── ❌ log lỗi (MySQL vẫn có hotel, sửa bằng /reindex)
//comment eng 
important make only dev environment that i profile 
create for me an endpoint create a hotel for dev @Profile only i already created in dev folder 
