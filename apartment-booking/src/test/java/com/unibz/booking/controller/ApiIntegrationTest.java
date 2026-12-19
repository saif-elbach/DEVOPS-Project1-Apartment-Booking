package com.unibz.booking.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end through HTTP: status codes, JSON bodies and the Location header. */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired MockMvc mvc;

    private long createApartment(String name) throws Exception {
        String json = mvc.perform(post("/api/apartments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"address\":\"Via Roma 1\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/apartments/")))
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    void bookingLifecycleUsesProperStatusCodes() throws Exception {
        long id = createApartment("Lifecycle loft");
        String booking = "{\"apartmentId\":" + id + ",\"guestName\":\"Anna\",\"startDate\":\"2027-06-01\",\"endDate\":\"2027-06-05\"}";

        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(booking))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.apartmentId").value(id))
                .andExpect(jsonPath("$.guestName").value("Anna"));

        mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(booking))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mvc.perform(get("/api/apartments").param("from", "2027-06-02").param("to", "2027-06-03"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + id + ")]").isEmpty());
    }

    @Test
    void invalidInputGives400AndUnknownIdGives404() throws Exception {
        mvc.perform(post("/api/apartments").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("name")));
        mvc.perform(get("/api/apartments/999999")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/bookings/999999")).andExpect(status().isNotFound());
    }

    @Test
    void openApiSpecIsServed() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Apartment Booking API"));
    }
}
