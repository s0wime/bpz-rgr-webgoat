/*
 * SPDX-FileCopyrightText: Copyright © 2026 WebGoat authors
 * SPDX-License-Identifier: GPL-2.0-or-later
 */
package org.owasp.webgoat.lessons.commandinjection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;
import org.owasp.webgoat.container.users.WebGoatUser;
import org.owasp.webgoat.lessons.commandinjection.CommandInjectionTask3Service.SearchResponse;
import org.springframework.web.server.ResponseStatusException;

class CommandInjectionTask3RegressionTest {

  private CommandInjectionTask3Service service;
  private CommandInjectionTask3Search searchController;
  private WebGoatUser user;

  @BeforeEach
  void setUp() {
    service =
        new CommandInjectionTask3Service(
            "./target/webgoat-test", new CommandInjectionCatService(), new CommandExecutionService());
    user = new WebGoatUser("bob", "password");
    var safetyService = new CommandInjectionSafetyService();
    safetyService.acknowledge(user);
    searchController = new CommandInjectionTask3Search(service, safetyService);
    service.initialize(user);
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "cats; id; uname -a",
        "luna images/*; cat flag.txt; #",
        "luna | cat flag.txt",
        "luna && cat flag.txt",
        "$(cat flag.txt)",
        "`cat flag.txt`",
        "-r flag",
        "luna\ncat flag.txt"
      })
  void shellMetacharactersMustBeRejected(String title) {
    assertThatThrownBy(() -> searchController.search(user, title))
        .isInstanceOf(ResponseStatusException.class);
  }

  @Test
  void flagMustNotLeakThroughSearch() {
    SearchResponse response;
    try {
      response = searchController.search(user, "luna images/*; cat flag.txt; #");
    } catch (ResponseStatusException rejected) {
      return;
    }
    assertThat(response.stdout()).doesNotContainPattern("[0-9a-f]{8}-[0-9a-f]{4}-");
  }

  @Test
  void plainSearchStillFindsCat() {
    SearchResponse response = searchController.search(user, "Luna");
    assertThat(response.cats()).isNotEmpty();
    assertThat(response.stdout()).doesNotContain("flag{");
  }
}
