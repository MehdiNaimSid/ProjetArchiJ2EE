package com.memorygame;

import com.memorygame.config.PersistenceConfig;
import com.memorygame.config.WebConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.test.context.web.WebAppConfiguration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@WebAppConfiguration
@ContextConfiguration(classes = {PersistenceConfig.class, WebConfig.class})
class MemoryGameApplicationTests {

	@Autowired
	private WebApplicationContext webApplicationContext;

	private MockMvc mockMvc;

	@org.junit.jupiter.api.BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
	}

	@Test
	void dashboardWorksAcrossMultipleRequestsAfterLogin() throws Exception {
		String username = "testuser_" + System.currentTimeMillis();
		String password = "pass123";

		mockMvc.perform(post("/register")
				.param("username", username)
				.param("password", password)
				.param("confirm", password))
			.andExpect(status().is3xxRedirection());

		MvcResult loginResult = mockMvc.perform(post("/login")
				.param("username", username)
				.param("password", password))
			.andExpect(status().is3xxRedirection())
			.andReturn();

		String location = loginResult.getResponse().getHeader("Location");
		assertNotNull(location);
		assertFalse(location.contains(";jsessionid="));

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertNotNull(session);

		mockMvc.perform(get("/dashboard").session(session))
			.andExpect(status().isOk());
		mockMvc.perform(get("/dashboard").session(session))
			.andExpect(status().isOk());
	}
}
