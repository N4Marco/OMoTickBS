package com.n4marco.omotickbsserver.location.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
// Bỏ qua các field JSON dư thừa từ Nominatim
@JsonIgnoreProperties(ignoreUnknown = true)
public class NominatimResponse {

    @JsonProperty("display_name") // Map field "display_name" trong JSON vào biến này
    private String displayName;

    private Address address;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Address {
        private String state;
        private String city;
        private String province;
        // Nominatim có thể trả về các field khác nhau tùy quốc gia/vùng,
        // ta cứ khai báo sẵn những thứ liên quan đến tỉnh/thành.
    }
}