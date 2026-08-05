package com.farmhouse.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Jackson 全局序列化配置
 * <p>
 * 将 Long/long 类型统一序列化为 JSON 字符串。
 * 原因：订单等表使用雪花算法 ID（如 2084619594933059585），超过 JS Number 的
 * 安全整数范围（2^53 ≈ 9.007e15），前端 JSON.parse 后末位精度丢失，
 * 导致按 ID 操作订单（取消/确认/接单等）时后端查无此单，报"订单不存在"。
 * 序列化为字符串后前端以字符串形式持有 ID，回传时不丢失精度。
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer longToStringCustomizer() {
        return builder -> builder
                .serializerByType(Long.class, ToStringSerializer.instance)
                .serializerByType(Long.TYPE, ToStringSerializer.instance);
    }
}
