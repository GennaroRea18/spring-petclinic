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
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.util.StringUtils;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import jakarta.validation.Valid;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Wick Dynex
 */
@Controller
@RequestMapping("/owners/{ownerId}")
class PetController {

	private static final String VIEWS_PETS_CREATE_OR_UPDATE_FORM = "pets/createOrUpdatePetForm";

	private final OwnerRepository owners;

	private final PetTypeRepository types;

	public PetController(OwnerRepository owners, PetTypeRepository types) {

		this.owners = owners;
		this.types = types;
	}

	@ModelAttribute("types")
	public Collection<String> populatePetTypes() {
		return this.types.findPetTypes().stream().map(PetType::getName).toList();
	}

	public Owner findOwner(int ownerId) {

		Optional<Owner> optionalOwner = this.owners.findById(ownerId);

		return optionalOwner.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + ownerId + ". Please ensure the ID is correct "));
	}

	@ModelAttribute
	public void preparePetForm(@PathVariable("ownerId") int ownerId,
			@PathVariable(name = "petId", required = false) Integer petId, Map<String, Object> model) {

		Owner owner = findOwner(ownerId);

		model.put("owner", owner);

		if (petId == null) {
			model.put("pet", new PetForm());
		}
		else {
			Pet pet = findPet(owner, petId);
			model.put("pet", new PetForm(pet));
		}
	}

	private Pet findPet(Owner owner, int petId) {

		Pet pet = owner.getPet(petId);

		if (pet == null) {
			throw new IllegalArgumentException(
					"Pet with id " + petId + " not found for owner with id " + owner.getId() + ".");
		}

		return pet;
	}

	@InitBinder("owner")
	public void initOwnerBinder(WebDataBinder dataBinder) {
		dataBinder.setDeclarativeBinding(true);
	}

	@InitBinder("pet")
	public void initPetBinder(WebDataBinder dataBinder) {
		dataBinder.setValidator(new PetValidator());
		dataBinder.setAllowedFields("name", "birthDate", "type");
	}

	@GetMapping("/pets/new")
	public String initCreationForm() {
		return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/pets/new")
	public String processCreationForm(@Valid @ModelAttribute("pet") PetForm petForm, BindingResult result,
			Map<String, Object> model, RedirectAttributes redirectAttributes) {

		Owner owner = (Owner) model.get("owner");

		if (StringUtils.hasText(petForm.getName()) && owner.getPet(petForm.getName(), true) != null) {

			result.rejectValue("name", "duplicate", "already exists");
		}

		validateBirthDate(petForm, result);

		PetType petType = resolvePetType(petForm, result);

		if (result.hasErrors()) {
			return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
		}

		Pet pet = new Pet();
		petForm.applyTo(pet, petType);

		try {
			owner.addPet(pet);
			this.owners.saveAndFlush(owner);
		}
		catch (DataIntegrityViolationException ex) {

			if (!isDuplicatePetNameViolation(ex)) {
				throw ex;
			}

			result.rejectValue("name", "duplicate", "already exists");

			return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
		}

		redirectAttributes.addFlashAttribute("message", "New Pet has been Added");

		return "redirect:/owners/{ownerId}";
	}

	@GetMapping("/pets/{petId}/edit")
	public String initUpdateForm() {
		return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
	}

	@PostMapping("/pets/{petId}/edit")
	public String processUpdateForm(@PathVariable("petId") int petId, @Valid @ModelAttribute("pet") PetForm petForm,
			BindingResult result, Map<String, Object> model, RedirectAttributes redirectAttributes) {

		Owner owner = (Owner) model.get("owner");

		Pet pet = findPet(owner, petId);

		String petName = petForm.getName();

		if (StringUtils.hasText(petName)) {

			Pet existingPet = owner.getPet(petName, false);

			if (existingPet != null && !Objects.equals(existingPet.getId(), petId)) {

				result.rejectValue("name", "duplicate", "already exists");
			}
		}

		validateBirthDate(petForm, result);

		PetType petType = resolvePetType(petForm, result);

		if (result.hasErrors()) {
			return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
		}

		try {
			petForm.applyTo(pet, petType);
			this.owners.saveAndFlush(owner);
		}
		catch (DataIntegrityViolationException ex) {

			if (!isDuplicatePetNameViolation(ex)) {
				throw ex;
			}

			result.rejectValue("name", "duplicate", "already exists");

			return VIEWS_PETS_CREATE_OR_UPDATE_FORM;
		}

		redirectAttributes.addFlashAttribute("message", "Pet details has been edited");

		return "redirect:/owners/{ownerId}";
	}

	private void validateBirthDate(PetForm petForm, BindingResult result) {

		if (petForm.getBirthDate() != null && petForm.getBirthDate().isAfter(LocalDate.now())) {

			result.rejectValue("birthDate", "typeMismatch.birthDate");
		}
	}

	private PetType resolvePetType(PetForm petForm, BindingResult result) {

		if (!StringUtils.hasText(petForm.getType())) {
			return null;
		}

		for (PetType type : this.types.findPetTypes()) {

			if (Objects.equals(type.getName(), petForm.getType())) {
				return type;
			}
		}

		result.rejectValue("type", "typeMismatch", "Unknown pet type");

		return null;
	}

	private boolean isDuplicatePetNameViolation(DataIntegrityViolationException ex) {

		String message = ex.getMessage();

		return message != null && message.toLowerCase().contains("unique_owner_pet_name");
	}

}