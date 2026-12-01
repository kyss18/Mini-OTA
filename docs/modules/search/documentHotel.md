```java


@Document(indexName = "hotels")
@Data
public class HotelDocument {

    @Id
    private String id;

    @Field(type = FieldType.Text)
    private String name;

    @Field(type = FieldType.Text)
    private String address;

    @Field(type = FieldType.Long)
    private Long wardId;

    @Field(type = FieldType.Text)
    private String wardName;

    @Field(type = FieldType.Long)
    private Long provinceId;

    @Field(type = FieldType.Text)
    private String provinceName;

    @GeoPointField
    private GeoPoint location;

    public static HotelDocument from(Hotel h) {
        HotelDocument d = new HotelDocument();
        d.setId(String.valueOf(h.getId()));
        d.setName(h.getName());
        d.setAddress(h.getAddress());

        if (h.getWard() != null) {
            d.setWardId(h.getWard().getId());
            d.setWardName(h.getWard().getName());
        }
        if (h.getProvince() != null) {
            d.setProvinceId(h.getProvince().getId());
            d.setProvinceName(h.getProvince().getName());
        }

        Double lat = toDouble(h.getLatitude());
        Double lon = toDouble(h.getLongitude());
        if (lat != null && lon != null) {