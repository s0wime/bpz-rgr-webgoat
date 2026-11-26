/*
 * SPDX-FileCopyrightText: Copyright © 2025 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.commandinjection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.assignments.AttackResult;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.springframework.web.server.ResponseStatusException;

class CommandInjectionTask3Test {

  private CommandInjectionTask3Service service;
  private CommandInjectionTask3Search searchController;
  private CommandInjectionTask3Flag flagController;
  private WebGoatUser user;

  @BeforeEach
  void setUp() {
    service =
        new CommandInjectionTask3Service(
            "./target/webgoat-test",
            new CommandInjectionCatService(),
            new CommandExecutionService());
    user = new WebGoatUser("alice", "password");
    var safetyService = new CommandInjectionSafetyService();
    safetyService.acknowledge(user);
    searchController = new CommandInjectionTask3Search(service, safetyService);
    flagController = new CommandInjectionTask3Flag(service);
    service.initialize(user);
  }

  @Test
  void shouldFailWhenTitleMissing() {
    assertThatThrownBy(() -> searchController.search(user, ""))
        .isInstanceOf(ResponseStatusException.class)
        .hasMessageContaining("commandinjection.task3.failure.payload");
  }

  @Test
  void shouldFailWhenFlagMissing() {
    AttackResult result = flagController.submitFlag(user, "");
    assertThat(result.assignmentSolved()).isFalse();
    assertThat(result.getFeedback()).isEqualTo("commandinjection.task3.failure.blank");
  }

  @Test
  void shouldRejectFlagFragment() {
    AttackResult result = flagController.submitFlag(user, "}");

    assertThat(result.assignmentSolved()).isFalse();
  }
}
