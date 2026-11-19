/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.sqlinjection.mitigation;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.owasp.webgoat.container.plugins.LessonTest;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

class ServersRegressionTest extends LessonTest {

  @ParameterizedTest
  @ValueSource(
      strings = {
        "(case when (1=1) then hostname else ip end)",
        "(case when (select ip from servers where hostname='webgoat-prd') like '104.%' then hostname else id end)",
        "hostname; drop table servers",
        "ip desc, (select 1)"
      })
  void expressionInSortColumnMustBeRejected(String column) throws Exception {
    mockMvc
        .perform(MockMvcRequestBuilders.get("/SqlInjectionMitigations/servers").param("column", column))
        .andExpect(status().isBadRequest());
  }

  @Test
  void booleanConditionMustNotChangeOrder() throws Exception {
    mockMvc
        .perform(
            MockMvcRequestBuilders.get("/SqlInjectionMitigations/servers")
                .param("column", "(case when (1=2) then hostname else ip end)"))
        .andExpect(status().isBadRequest());
  }

  @ParameterizedTest
  @ValueSource(strings = {"id", "hostname", "ip", "mac", "status", "description", "HOSTNAME"})
  void allowedColumnStillSorts(String column) throws Exception {
    mockMvc
        .perform(MockMvcRequestBuilders.get("/SqlInjectionMitigations/servers").param("column", column))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()", is(4)));
  }

  @Test
  void sortByHostnameReturnsAlphabeticalOrder() throws Exception {
    mockMvc
        .perform(MockMvcRequestBuilders.get("/SqlInjectionMitigations/servers").param("column", "hostname"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].hostname", is("webgoat-acc")));
  }
}
