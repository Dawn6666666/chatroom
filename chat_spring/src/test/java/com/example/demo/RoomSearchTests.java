package com.example.demo;

import com.example.demo.domain.User;
import com.example.demo.repository.UserDao;
import com.example.demo.service.RoomService;
import com.example.demo.token.TokenUtil;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.net.HttpCookie;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RoomSearchTests {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private RoomService rooms;
    @Autowired
    private UserDao users;
    @Autowired
    private TokenUtil tokens;

    @Test
    void anotherUserCanFindANumericRoomNameOrRoomId() throws Exception {
        User owner = createUser("群聊搜索创建者");
        User visitor = createUser("群聊搜索访客");
        int roomId = rooms.createRoom(owner.getUid(), "114514");
        Cookie cookie = sessionCookie(visitor);

        mvc.perform(get("/chatroom/searchrooms").cookie(cookie).param("keyword", "114514"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0][0]").value(roomId))
                .andExpect(jsonPath("$.data[0][1]").value("114514"));

        mvc.perform(get("/chatroom/searchrooms").cookie(cookie).param("keyword", "#" + roomId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0][0]").value(roomId));

        mvc.perform(get("/chatroom/searchrooms").cookie(cookie).param("roomId", Integer.toString(roomId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0][0]").value(roomId));
    }

    private User createUser(String name) {
        User user = new User();
        user.setUname(name);
        return users.save(user);
    }

    private Cookie sessionCookie(User user) {
        MockHttpServletResponse response = new MockHttpServletResponse();
        tokens.startSession(new MockHttpServletRequest(), response, user.getUid());
        HttpCookie cookie = HttpCookie.parse(response.getHeader("Set-Cookie")).get(0);
        return new Cookie(cookie.getName(), cookie.getValue());
    }
}
