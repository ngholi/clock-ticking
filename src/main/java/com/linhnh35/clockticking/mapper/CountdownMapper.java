package com.linhnh35.clockticking.mapper;

import com.linhnh35.clockticking.dto.LinkDto;
import com.linhnh35.clockticking.dto.SocialLinksDto;
import com.linhnh35.clockticking.model.CustomLink;
import com.linhnh35.clockticking.model.SocialLinks;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface CountdownMapper {

    CustomLink toEntity(LinkDto dto);
    LinkDto toDto(CustomLink link);

    List<CustomLink> toEntity(List<LinkDto> dtos);
    List<LinkDto> toDto(List<CustomLink> links);

    SocialLinks toEntity(SocialLinksDto dto);
    SocialLinksDto toDto(SocialLinks social);
}
