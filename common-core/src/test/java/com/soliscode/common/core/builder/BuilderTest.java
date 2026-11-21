/*
 * Copyright 2025 Evan Bergstrom
 * SPDX-License-Identifier: Apache-2.0
 */

package com.soliscode.common.core.builder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("Tests for Builder")
public class BuilderTest {

    public static class Member {
        private final String name;

        public Member(final String nameArg) {
            this.name = nameArg;
        }

        public String getName() {
            return name;
        }

        public static class Builder extends NestedBuilder<Organization.Builder, Builder, Member> {

            private Optional<String> nameOption;

            public Builder(final NestedAdder<Organization.Builder, Member> adder) {
                super(adder);
                nameOption = Optional.empty();
            }

            @Override
            public Builder self() {
                return this;
            }

            public Builder setName(final String name) {
                nameOption = Optional.of(name);
                return self();
            }

            @Override
            public Member build() {
                String name = nameOption.orElseThrow(() -> {
                    return new IncompleteBuilderException("Missing name");
                });
                return new Member(name);
            }

        }
    }

    public static class Organization {
        private final String title;
        private final List<Member> members;

        public Organization(final String titleArg, final List<Member> membersArg) {
            this.title = titleArg;
            this.members = membersArg;
        }

        public String getTitle() {
            return title;
        }

        public List<Member> getMembers() {
            return members;
        }

        public static class Builder implements com.soliscode.common.core.builder.Builder<Builder, Organization> {

            private Optional<String> titleOption;
            private final List<Member> members;

            public Builder() {
                this.titleOption = Optional.empty();
                this.members = new ArrayList<>();
            }

            public Builder(final Builder other) {
                this.titleOption = other.titleOption;
                this.members = new ArrayList<>(other.members);
            }

            @Override
            public Builder self() {
                return this;
            }

            @Override
            public Builder copy() {
                return new Builder(this);
            }

            public Builder setTitle(final String title) {
                this.titleOption = Optional.of(title);
                return self();
            }

            public Member.Builder addMember() {
                return new Member.Builder(new NestedAdder<Builder, Member>(this, members::add));
            }

            @Override
            public Builder validate() {
                if (titleOption.isEmpty()) {
                    throw new InvalidBuilderException();
                }
                if (titleOption.get().equals("WrongTitle")) {
                    throw new InvalidBuilderException("Wrong Title");
                }
                return self();
            }

            @Override
            public Organization build() {
                String title = titleOption.orElseThrow(() -> {
                    return new IncompleteBuilderException();
                });
                return new Organization(title, new ArrayList<>(members));
            }
        }
    }

    @Test
    public void testMinimalBuilder() {
        Organization org = new Organization.Builder().setTitle("TestTitle").build();
        assertThat(org.getTitle()).isEqualTo("TestTitle");
        assertThat(org.getMembers()).isEmpty();
    }

    @Test
    public void testCompleteBuilder() {
        Organization org = new Organization.Builder()
            .setTitle("TestTitle")
            .addMember()
                .setName("Person1")
                .done()
            .build();

        assertThat(org.getTitle()).isEqualTo("TestTitle");
        assertThat(org.getMembers()).hasSize(1);
        assertThat(org.getMembers().getFirst().getName()).isEqualTo("Person1");
    }

    @Test
    public void testIncompleteBuilder() {
        assertThrows(IncompleteBuilderException.class, () -> {
            new Organization.Builder().build();
        });

        assertThrows(IncompleteBuilderException.class, () -> {
            new Organization.Builder()
                .setTitle("")
                .addMember()
                    .done()
                .build();
        });
    }

    @Test
    public void testValidationSucccess() {
        assertDoesNotThrow(() -> {
            new Organization.Builder()
                .setTitle("")
                .validate()
                .build();
        });
    }

    @Test
    public void testValidationFailure() {
        assertThrows(InvalidBuilderException.class, () -> {
            new Organization.Builder()
                .validate()
                .build();
        });

        InvalidBuilderException exception = assertThrows(InvalidBuilderException.class, () -> {
            new Organization.Builder()
                .setTitle("WrongTitle")
                .validate()
                .build();
        });

        assertThat(exception.getMessage()).isEqualTo("Wrong Title");
    }

    public static class SimpleBuilder implements Builder<SimpleBuilder, String> {

        @Override
        public SimpleBuilder self() {
            return this;
        }

        @Override
        public SimpleBuilder copy() {
            return new SimpleBuilder();
        }

        @Override
        public String build() {
            return "";
        }
    }

    @Test
    public void testDefaultValidate() {
        SimpleBuilder builder = new SimpleBuilder();

        assertDoesNotThrow(() -> {
            builder.validate();
        });
    }
}
