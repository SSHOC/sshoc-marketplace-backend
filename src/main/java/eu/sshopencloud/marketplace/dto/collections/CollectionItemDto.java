package eu.sshopencloud.marketplace.dto.collections;

import java.time.ZonedDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

import eu.sshopencloud.marketplace.conf.datetime.ApiDateTimeFormatter;
import eu.sshopencloud.marketplace.dto.auth.UserDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class CollectionItemDto {

    private Long id;

    private String persistentId;

    private boolean isSuggested;

    private String comment;

    private String type;

    private String title;

    private String description;

    private String category;

    // populated only for suggested items
    private UserDto suggestedBy;

    @Schema(format = "date-time", example = ApiDateTimeFormatter.outputDateTimeExample)
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = ApiDateTimeFormatter.outputDateTimePattern)
    private ZonedDateTime suggestedAt;
}
