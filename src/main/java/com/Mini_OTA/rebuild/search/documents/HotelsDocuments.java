package com.Mini_OTA.rebuild.search.documents;

import com.Mini_OTA.rebuild.domain.Hotel;
import com.Mini_OTA.rebuild.domain.Province;
import com.Mini_OTA.rebuild.domain.Ward;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.GeoPointField;
import org.springframework.data.elasticsearch.annotations.InnerField;
import org.springframework.data.elasticsearch.annotations.MultiField;
import org.springframework.data.elasticsearch.annotations.Setting;
import org.springframework.data.elasticsearch.annotations.WriteTypeHint;
import org.springframework.data.elasticsearch.core.geo.GeoPoint;

// Search-side copy of a Hotel, stored in the Elasticsearch index "hotels".
// MySQL stays the source of truth; this document is rebuilt from the saved
// Hotel entity via HotelsDocuments.from(hotel).
// storeIdInSource = false: the id lives only in ES "_id", not duplicated in _source.
// writeTypeHint = FALSE: don't write the "_class" field into each document.
// Analyzers/normalizer live in resources/elasticsearch/hotels-settings.json.
@Data
@Document(indexName = "hotels", storeIdInSource = false, writeTypeHint = WriteTypeHint.FALSE)
@Setting(settingPath = "/elasticsearch/hotels-settings.json")
public class HotelsDocuments {

    @Id
    private String id;

    // Numeric copy of the id for tie-break sorting (string _id sorts "10" before "2").
    @Field(type = FieldType.Long)
    private Long hotelId;

    // Every name field is lowercased AND accent-folded (asciifolding), so
    // "ho guom", "Hồ Gươm" and "HỒ GƯƠM" all match "Khách sạn Hồ Gươm".
    // name          : full text (typo matching)
    // name.keyword  : whole name lowercased + folded -> exact match, "starts with", sorting
    // name.prefix   : edge n-grams of every word at index time, plain folded
    //                 words at search time -> matches the beginning of any word
    // Changing these needs POST /api/v1/dev/hotels/index/rebuild.
    @MultiField(
            mainField = @Field(type = FieldType.Text, analyzer = "name_folded"),
            otherFields = {
                    @InnerField(suffix = "keyword", type = FieldType.Keyword, normalizer = "lowercase_normalizer"),
                    @InnerField(suffix = "prefix", type = FieldType.Text,
                            analyzer = "name_prefix_index", searchAnalyzer = "name_folded")
            })
    private String name;

    // First word of the name, lowercased + folded -> typo (fuzzy) matching.
    @Field(type = FieldType.Keyword, normalizer = "lowercase_normalizer")
    private String nameFirstWord;

    @Field(type = FieldType.Text)
    private String address;

    // Ward/Province ids are String codes in this codebase, so Keyword (exact match).
    @Field(type = FieldType.Keyword)
    private String wardId;

    @Field(type = FieldType.Text)
    private String wardName;

    @Field(type = FieldType.Keyword)
    private String provinceId;

    @Field(type = FieldType.Text)
    private String provinceName;

    @GeoPointField
    private GeoPoint location;

    // Static factory: map a saved (MySQL) Hotel to its search document.
    // Call it inside the transaction so the lazy ward/province are still loadable.
    public static HotelsDocuments from(Hotel h) {
        HotelsDocuments d = new HotelsDocuments();
        d.setId(String.valueOf(h.getId()));
        d.setHotelId(h.getId());
        d.setName(h.getName());
        d.setNameFirstWord(firstWord(h.getName()));
        d.setAddress(h.getAddress());

        Ward ward = h.getWard();
        if (ward != null) {
            d.setWardId(ward.getId());
            d.setWardName(ward.getName());
            Province province = ward.getProvince();
            if (province != null) {
                d.setProvinceId(province.getId());
                d.setProvinceName(province.getName());
            }
        }

        // Hotel stores lat/lng as String; only set location when both parse.
        Double lat = toDouble(h.getLatitude());
        Double lon = toDouble(h.getLongitude());
        if (lat != null && lon != null) {
            d.setLocation(new GeoPoint(lat, lon));
        }
        return d;
    }

    private static String firstWord(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        return name.trim().split("\\s+")[0];
    }

    private static Double toDouble(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.valueOf(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
