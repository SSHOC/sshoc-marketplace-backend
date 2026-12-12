package eu.sshopencloud.marketplace.dto.search;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

import com.fasterxml.jackson.annotation.JsonFormat;

import eu.sshopencloud.marketplace.conf.datetime.ApiDateTimeFormatter;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SearchCollection {

    private Long id;
    private String title;
    private String description;
    private boolean visible;
    private boolean recommended;
    private int itemsCount;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = ApiDateTimeFormatter.outputDateTimePattern)
    private Date createdAt;

    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = ApiDateTimeFormatter.outputDateTimePattern)
    private Date updatedAt;
}
