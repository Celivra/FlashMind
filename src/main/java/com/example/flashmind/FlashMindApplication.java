package com.example.flashmind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 应用入口。Spring 从当前包向下扫描各业务模块和配置。 */
@SpringBootApplication
public class FlashMindApplication {

	public static void main(String[] args) {
		SpringApplication.run(FlashMindApplication.class, args);
	}

}
