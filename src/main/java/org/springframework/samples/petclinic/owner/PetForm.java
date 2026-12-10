/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

/**
 * Form object for creating and updating pets without binding HTTP parameters directly to
 * persistent entities.
 */
public class PetForm {

	private String name;

	@DateTimeFormat(pattern = "yyyy-MM-dd")
	private LocalDate birthDate;

	private String type;

	private final boolean newPet;

	public PetForm() {
		this.newPet = true;
	}

	PetForm(Pet pet) {
		this.newPet = pet.isNew();
		this.name = pet.getName();
		this.birthDate = pet.getBirthDate();
		this.type = pet.getType() != null ? pet.getType().getName() : null;
	}

	public String getName() {
		return this.name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public LocalDate getBirthDate() {
		return this.birthDate;
	}

	public void setBirthDate(LocalDate birthDate) {
		this.birthDate = birthDate;
	}

	public String getType() {
		return this.type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public boolean isNew() {
		return this.newPet;
	}

	void applyTo(Pet pet, PetType petType) {
		pet.setName(this.name);
		pet.setBirthDate(this.birthDate);
		pet.setType(petType);
	}

}
