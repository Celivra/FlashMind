package com.example.flashmind.module.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.flashmind.module.user.entity.User;

/** 用户表的 MyBatis-Plus 映射，账号和邮箱的查询条件由用户服务构造。 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
