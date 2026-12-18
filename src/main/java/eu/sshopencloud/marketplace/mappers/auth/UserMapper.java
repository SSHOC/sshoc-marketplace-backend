package eu.sshopencloud.marketplace.mappers.auth;

import eu.sshopencloud.marketplace.dto.auth.UserDto;
import eu.sshopencloud.marketplace.dto.auth.OAuthRegistrationDto;
import eu.sshopencloud.marketplace.model.auth.User;
import org.mapstruct.Mapper;
import org.mapstruct.Named;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper
public interface UserMapper {

    UserMapper INSTANCE = Mappers.getMapper(UserMapper.class);

    UserDto toDto(User user);

    List<UserDto> toDto(List<User> users);

    OAuthRegistrationDto toOAuthRegistrationDto(User user);

    /**
     * Maps to the public user shape used for user references in responses
     * (collection owner, item informationContributor, collection item
     * suggester): identity fields only - email and account metadata are
     * deliberately not exposed. Must be selected explicitly via
     * qualifiedByName, since the unqualified toDto maps the full user.
     */
    @Named("toPublicUserDto")
    default UserDto toPublicUserDto(User user) {
        if (user == null) {
            return null;
        }
        UserDto userDto = new UserDto();
        userDto.setId(user.getId());
        userDto.setUsername(user.getUsername());
        userDto.setDisplayName(user.getDisplayName());
        return userDto;
    }

}
