package com.software.dev.mapper;

import com.software.dev.entity.EnvVariable;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EnvVariableMapper {
    List<EnvVariable> selectAll();

    List<EnvVariable> selectAllEnabled();

    EnvVariable selectById(@Param("id") String id);

    EnvVariable selectByKey(@Param("varKey") String varKey);

    int insert(EnvVariable variable);

    int update(EnvVariable variable);

    int updateEnabled(@Param("id") String id, @Param("enabled") Boolean enabled);

    int deleteById(@Param("id") String id);
}
