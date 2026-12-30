package com.jobtrackpro;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.jobtrackpro.repository.InterviewRoundRepository;
import com.jobtrackpro.repository.JobRepository;
import com.jobtrackpro.repository.ReminderRepository;
import com.jobtrackpro.repository.UserRepository;

/**
 * User A owns a job, an interview round and a reminder. User B is logged in with a
 * valid token and tries to reach them. Requests go through the real security filter.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccessControlTests {

    private static final String PASSWORD = "password123";

    @Autowired MockMvc mvc;
    @Autowired JobRepository jobs;
    @Autowired InterviewRoundRepository rounds;
    @Autowired ReminderRepository reminders;
    @Autowired UserRepository users;

    String emailA;
    String tokenA;
    String tokenB;
    long jobA;
    long roundA;
    long reminderA;

    @BeforeEach
    void setUp() throws Exception {
        emailA = newEmail();
        tokenA = register(emailA);
        tokenB = register(newEmail());
        jobA = id(as(tokenA, post("/jobs"), job("Acme")), "$.id");
        roundA = id(as(tokenA, post("/interviews").param("jobId", "" + jobA), "{\"title\":\"Technical\"}"), "$.roundId");
        reminderA = id(as(tokenA, post("/reminders"), "{\"message\":\"Follow up\"}"), "$.reminderId");
    }

    // ---------- Interview rounds ----------

    @Test
    void userBCannotReadUserAsRounds() throws Exception {
        as(tokenB, get("/interviews").param("jobId", "" + jobA)).andExpect(status().isForbidden());
    }

    @Test
    void userBCannotAddRoundToUserAsJob() throws Exception {
        as(tokenB, post("/interviews").param("jobId", "" + jobA), "{\"title\":\"Hacked\"}")
                .andExpect(status().isForbidden());
        assertEquals(1, rounds.findByJob_Id(jobA).size());
    }

    @Test
    void userBCannotDeleteUserAsRound() throws Exception {
        as(tokenB, delete("/interviews/" + roundA)).andExpect(status().isForbidden());
        assertTrue(rounds.existsById(roundA));
    }

    @Test
    void userBCannotOverwriteUserAsRoundBySendingItsId() throws Exception {
        long jobB = id(as(tokenB, post("/jobs"), job("Globex")), "$.id");
        as(tokenB, post("/interviews").param("jobId", "" + jobB),
                "{\"roundId\":" + roundA + ",\"title\":\"Hacked\"}");
        assertEquals("Technical", rounds.findById(roundA).orElseThrow().getTitle());
    }

    // ---------- Jobs ----------

    @Test
    void userBCannotSeeUserAsJobs() throws Exception {
        as(tokenB, get("/jobs")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        as(tokenB, get("/jobs/status").param("status", "Interview")).andExpect(jsonPath("$", hasSize(0)));
        as(tokenB, get("/jobs/stats")).andExpect(jsonPath("$.Interview").value(0));
    }

    @Test
    void userBCannotEditUserAsJob() throws Exception {
        as(tokenB, put("/jobs/" + jobA), job("Hacked")).andExpect(status().isForbidden());
        assertEquals("Acme", jobs.findById(jobA).orElseThrow().getCompany());
    }

    @Test
    void userBCannotDeleteUserAsJob() throws Exception {
        as(tokenB, delete("/jobs/" + jobA)).andExpect(status().isForbidden());
        assertTrue(jobs.existsById(jobA));
    }

    // ---------- Reminders ----------

    @Test
    void userBCannotSeeUserAsReminders() throws Exception {
        as(tokenB, get("/reminders")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void userBCannotDeleteUserAsReminder() throws Exception {
        as(tokenB, delete("/reminders/" + reminderA)).andExpect(status().isForbidden());
        assertTrue(reminders.existsById(reminderA));
    }

    @Test
    void userBCannotOverwriteUserAsReminderBySendingItsId() throws Exception {
        as(tokenB, post("/reminders"), "{\"reminderId\":" + reminderA + ",\"message\":\"Hacked\"}");
        assertEquals("Follow up", reminders.findById(reminderA).orElseThrow().getMessage());
    }

    @Test
    void remindersDoNotExposeUserOrPasswordHash() throws Exception {
        as(tokenA, get("/reminders")).andExpect(jsonPath("$", hasSize(1)))
                .andExpect(content().string(not(containsString("password"))));
    }

    // ---------- Dashboard ----------

    @Test
    void userBCannotReadUserAsDashboardByPassingUserId() throws Exception {
        String idA = "" + users.findByEmail(emailA).orElseThrow().getId();
        for (String path : new String[] {"total", "interviews", "offers"}) {
            as(tokenB, get("/dashboard/" + path).param("userId", idA)).andExpect(content().string("0"));
        }
        as(tokenB, get("/dashboard/success-rate").param("userId", idA)).andExpect(content().string("0.0"));
        as(tokenA, get("/dashboard/total")).andExpect(content().string("1"));
        as(tokenA, get("/dashboard/interviews")).andExpect(content().string("1"));
    }

    // ---------- Accounts ----------

    @Test
    void registeringWithAnExistingUserIdDoesNotTakeOverThatAccount() throws Exception {
        long idA = users.findByEmail(emailA).orElseThrow().getId();
        json(post("/auth/register"), "{\"id\":" + idA + ",\"name\":\"Mallory\",\"email\":\"" + newEmail()
                + "\",\"password\":\"" + PASSWORD + "\",\"role\":\"ADMIN\"}");
        assertEquals(emailA, users.findById(idA).orElseThrow().getEmail());
    }

    // ---------- Status codes ----------

    @Test
    void missingOrInvalidTokenGives401() throws Exception {
        mvc.perform(get("/jobs")).andExpect(status().isUnauthorized());
        as("not-a-real-token", get("/jobs")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownEmailGiveTheSame401() throws Exception {
        for (String email : new String[] {emailA, newEmail()}) {
            json(post("/auth/login"), "{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Incorrect email or password"));
        }
    }

    @Test
    void unknownIdsGive404() throws Exception {
        as(tokenA, put("/jobs/999999"), job("X")).andExpect(status().isNotFound());
        as(tokenA, delete("/jobs/999999")).andExpect(status().isNotFound());
        as(tokenA, get("/interviews").param("jobId", "999999")).andExpect(status().isNotFound());
        as(tokenA, post("/interviews").param("jobId", "999999"), "{}").andExpect(status().isNotFound());
        as(tokenA, delete("/interviews/999999")).andExpect(status().isNotFound());
        as(tokenA, delete("/reminders/999999")).andExpect(status().isNotFound());
    }

    @Test
    void editingWithBlankFieldsGives400AndChangesNothing() throws Exception {
        as(tokenA, put("/jobs/" + jobA), "{\"company\":\" \",\"role\":\"\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.company").exists()).andExpect(jsonPath("$.role").exists());
        assertEquals("Acme", jobs.findById(jobA).orElseThrow().getCompany());
    }

    @Test
    void editAcceptsTheFullJobTheFrontendSendsBack() throws Exception {
        as(tokenA, put("/jobs/" + jobA), "{\"id\":" + jobA + ",\"company\":\"Acme\",\"role\":\"Lead\","
                + "\"interviewRounds\":[{\"roundId\":" + roundA + ",\"title\":\"Technical\"}]}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("Lead"));
        assertTrue(rounds.existsById(roundA));
    }

    @Test
    void badInputGives400AndDuplicateEmailGives409() throws Exception {
        as(tokenA, post("/jobs"), "{\"role\":\"\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.company").exists());
        as(tokenA, post("/jobs"), "{not json").andExpect(status().isBadRequest());
        as(tokenA, get("/interviews")).andExpect(status().isBadRequest());
        json(post("/auth/register"), account(emailA)).andExpect(status().isConflict());
    }

    // ---------- The owner can still do everything ----------

    @Test
    void ownerCanReadEditAndDeleteOwnData() throws Exception {
        json(post("/auth/login"), account(emailA)).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
        as(tokenA, get("/interviews").param("jobId", "" + jobA)).andExpect(jsonPath("$", hasSize(1)));
        as(tokenA, put("/jobs/" + jobA), "{\"company\":\"Acme\",\"role\":\"Dev\",\"location\":\"Pune\",\"status\":\"Offer\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.location").value("Pune"));
        as(tokenA, delete("/interviews/" + roundA)).andExpect(status().isOk());
        assertFalse(rounds.existsById(roundA));
        as(tokenA, delete("/reminders/" + reminderA)).andExpect(status().isOk());
        assertFalse(reminders.existsById(reminderA));
        as(tokenA, delete("/jobs/" + jobA)).andExpect(status().isOk());
        assertFalse(jobs.existsById(jobA));
    }

    // ---------- Helpers ----------

    private static String newEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private static String account(String email) {
        return "{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}";
    }

    private static String job(String company) {
        return "{\"company\":\"" + company + "\",\"role\":\"Developer\",\"status\":\"Interview\"}";
    }

    private String register(String email) throws Exception {
        String body = json(post("/auth/register"), account(email)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private ResultActions json(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions as(String token, MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + token));
    }

    private ResultActions as(String token, MockHttpServletRequestBuilder request, String body) throws Exception {
        return json(request.header("Authorization", "Bearer " + token), body);
    }

    private long id(ResultActions result, String path) throws Exception {
        String body = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, path)).longValue();
    }
}
