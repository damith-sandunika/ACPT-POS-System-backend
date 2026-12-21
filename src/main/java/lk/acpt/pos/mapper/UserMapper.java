package lk.acpt.pos.mapper;

import lk.acpt.pos.dto.response.UserResponse;
import lk.acpt.pos.entity.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {
    UserResponse toResponse(User user);
}
