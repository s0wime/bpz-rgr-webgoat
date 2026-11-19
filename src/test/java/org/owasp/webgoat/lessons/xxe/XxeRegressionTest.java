/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.xxe;

import static org.hamcrest.CoreMatchers.containsString;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.WithWebGoatUser;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WithWebGoatUser
class XxeRegressionTest extends LessonTest {

  private static final String SECRET = "rgr-xxe-secret-7f3a";

  @TempDir Path tempDir;

  private String externalEntityPayload() throws Exception {
    Path target = Files.writeString(tempDir.resolve("secret.txt"), SECRET + " etc Windows");
    return """
        <?xml version="1.0" encoding="UTF-8"?>
        <!DOCTYPE comment [ <!ENTITY xxe SYSTEM "%s"> ]>
        <comment><text>&xxe;</text></comment>
        """
        .formatted(target.toUri());
  }

  @ParameterizedTest
  @ValueSource(strings = {"/xxe/simple", "/xxe/content-type"})
  void externalEntityMustNotReadLocalFile(String endpoint) throws Exception {
    mockMvc
        .perform(
            MockMvcRequestBuilders.post(endpoint)
                .contentType(MediaType.APPLICATION_XML)
                .content(externalEntityPayload()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("lessonCompleted", is(false)))
        .andExpect(jsonPath("$.output", not(containsString(SECRET))));
    mockMvc
        .perform(MockMvcRequestBuilders.get("/xxe/comments"))
        .andExpect(content().string(not(containsString(SECRET))));
  }

  @Test
  void blindEndpointMustNotResolveExternalEntity() throws Exception {
    mockMvc
        .perform(
            MockMvcRequestBuilders.post("/xxe/blind")
                .contentType(MediaType.APPLICATION_XML)
                .content(externalEntityPayload()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("lessonCompleted", is(false)));
    mockMvc
        .perform(MockMvcRequestBuilders.get("/xxe/comments"))
        .andExpect(content().string(not(containsString(SECRET))));
  }

  @Test
  void plainXmlCommentIsStillAccepted() throws Exception {
    mockMvc
        .perform(
            MockMvcRequestBuilders.post("/xxe/simple")
                .contentType(MediaType.APPLICATION_XML)
                .content("<?xml version=\"1.0\"?><comment><text>rgr plain comment</text></comment>"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("lessonCompleted", is(false)));
    mockMvc
        .perform(MockMvcRequestBuilders.get("/xxe/comments"))
        .andExpect(content().string(containsString("rgr plain comment")));
  }
}
