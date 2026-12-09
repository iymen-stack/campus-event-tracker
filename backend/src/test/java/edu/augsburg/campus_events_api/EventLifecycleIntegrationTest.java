package edu.augsburg.campus_events_api;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:cet_lifecycle_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.sql.init.mode=always"
})
@AutoConfigureMockMvc
@Transactional
class EventLifecycleIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void createsRetrievesAndDeletesEvent() throws Exception {
        int initialCount = eventCount();
        int locationId = jdbcTemplate.queryForObject(
                "SELECT MIN(location_id) FROM locations", Integer.class);
        String locationName = jdbcTemplate.queryForObject(
                "SELECT name FROM locations WHERE location_id = ?", String.class, locationId);

        mockMvc.perform(get("/api/locations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.location_id == " + locationId + ")].name")
                        .value(hasItem(locationName)));

        String title = "Integration Test Event";
        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(eventJson(title, locationId, "2030-01-01T19:00:00")))
                .andExpect(status().isCreated());

        assertEquals(initialCount + 1, eventCount());
        int eventId = jdbcTemplate.queryForObject(
                "SELECT event_id FROM events WHERE title = ?", Integer.class, title);
        String eventPath = "$[?(@.event_id == " + eventId + ")]";

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(eventPath + ".title").value(hasItem(title)))
                .andExpect(jsonPath(eventPath + ".category").value(hasItem("Testing")))
                .andExpect(jsonPath(eventPath + ".location_name").value(hasItem(locationName)));

        mockMvc.perform(delete("/api/events/{id}", eventId))
                .andExpect(status().isNoContent());

        assertEquals(initialCount, eventCount());
        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(eventPath).isEmpty());

        mockMvc.perform(delete("/api/events/{id}", eventId))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidCreationRequestsDoNotChangeDatabase() throws Exception {
        int initialCount = eventCount();
        int validLocation = jdbcTemplate.queryForObject(
                "SELECT MIN(location_id) FROM locations", Integer.class);
        int missingLocation = jdbcTemplate.queryForObject(
                "SELECT MAX(location_id) FROM locations", Integer.class) + 1;

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(eventJson("Invalid Location Test", missingLocation, "2030-01-01T19:00:00")))
                .andExpect(status().isBadRequest());
        assertEquals(initialCount, eventCount());

        mockMvc.perform(post("/api/events")
                .contentType(MediaType.APPLICATION_JSON)
                .content(eventJson("Invalid Time Test", validLocation, "2030-01-01T18:00:00")))
                .andExpect(status().isBadRequest());
        assertEquals(initialCount, eventCount());
    }

    private int eventCount() {
        return jdbcTemplate.queryForObject("SELECT COUNT(*) FROM events", Integer.class);
    }

    private String eventJson(String title, int locationId, String endTime) {
        return """
                {
                  "title": "%s",
                  "category": "Testing",
                  "locationId": %d,
                  "startTime": "2030-01-01T18:00:00",
                  "endTime": "%s"
                }
                """.formatted(title, locationId, endTime);
    }
}
