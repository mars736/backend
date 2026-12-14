package edu.t43;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.apache.ibatis.annotations.Mapper;

@io.swagger.v3.oas.annotations.OpenAPIDefinition(
        info = @io.swagger.v3.oas.annotations.info.Info(title = "T43 校园失物招领", version = "1.0"),
        security = @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth"))
@io.swagger.v3.oas.annotations.security.SecurityScheme(name = "bearerAuth",
        type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP, scheme = "bearer")
@SpringBootApplication
@MapperScan(basePackages = "edu.t43.mapper", annotationClass = Mapper.class)
public class T43Application {
    public static void main(String[] args) {
        SpringApplication.run(T43Application.class, args);
    }
}
