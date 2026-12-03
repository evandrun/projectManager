package com.ece354.projectmanager.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Uses a separate data file under target/ so tests never read or change the real workspace data.
@SpringBootTest(properties = "projectmanager.data-file=target/test-data/workspace.json")
@AutoConfigureMockMvc
class AccessControlTest {
    private static final String HEADER = "X-Workspace-Request";

    @Autowired
    private MockMvc mvc;

    private MockHttpSession login(String username, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/api/session").header(HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession();
    }

    @Test
    @DisplayName("FR-9: the workspace is blocked without logging in")
    void workspaceRequiresLogin() throws Exception {
        mvc.perform(get("/api/workspace")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("FR-9: a wrong password does not log in")
    void wrongPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/session").header(HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Alex\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("FR-9: a team member is not a manager and cannot create a project")
    void teamMemberCannotUseManagerFeatures() throws Exception {
        MockHttpSession session = login("Diego", "MemberDemo26!");

        mvc.perform(get("/api/workspace").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manager").value(false));

        mvc.perform(post("/api/projects").session(session).header(HEADER, "1")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("FR-9: the manager logs in and gets manager access")
    void managerGetsManagerAccess() throws Exception {
        MockHttpSession session = login("Ethan_mgr", "ManagerDemo26!");

        mvc.perform(get("/api/workspace").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.manager").value(true));
    }
}
