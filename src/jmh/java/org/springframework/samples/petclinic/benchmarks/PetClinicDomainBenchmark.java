package org.springframework.samples.petclinic.benchmarks;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.DynamicHalt;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.springframework.beans.support.MutableSortDefinition;
import org.springframework.beans.support.PropertyComparator;
import org.springframework.samples.petclinic.owner.Owner;
import org.springframework.samples.petclinic.owner.Pet;
import org.springframework.samples.petclinic.owner.Visit;
import org.springframework.samples.petclinic.vet.Specialty;
import org.springframework.samples.petclinic.vet.Vet;

@Warmup(iterations = 3, time = 1, timeUnit = TimeUnit.SECONDS)
@Measurement(iterations = 5, time = 2, timeUnit = TimeUnit.SECONDS)
@Fork(1)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@DynamicHalt(model = "oscnn")
public class PetClinicDomainBenchmark {

	@State(Scope.Thread)
	public static class ReadState {

		private List<Pet> pets;

		private List<Specialty> specialties;

		private String targetName;

		@Setup(Level.Iteration)
		public void setup() {
			Owner owner = new Owner();

			for (int i = 0; i < 100; i++) {
				Pet pet = new Pet();
				pet.setId(i + 1);
				pet.setName("Pet-" + i);
				owner.addPet(pet);
			}

			pets = new ArrayList<>(owner.getPets());
			targetName = "pet-99";

			if (pets.size() != 100) {
				throw new IllegalStateException(
						"Expected 100 pets in benchmark state");
			}

			Vet vet = new Vet();
			specialties = new ArrayList<>();

			for (int i = 0; i < 20; i++) {
				Specialty specialty = new Specialty();
				specialty.setId(i + 1);
				specialty.setName("Specialty-" + (20 - i));

				vet.addSpecialty(specialty);
				specialties.add(specialty);
			}

			verifySearchEquivalence(owner);
			verifySortingEquivalence(vet);
		}

		private void verifySearchEquivalence(Owner owner) {
			Pet expected = owner.getPet(targetName, false);

			Pet legacy = findPetLegacy(pets, targetName);
			Pet optimized = findPetOptimized(pets, targetName);

			if (expected == null
					|| legacy != expected
					|| optimized != expected) {
				throw new IllegalStateException(
						"Search implementations are not equivalent");
			}

			if (pets.get(pets.size() - 1) != expected) {
				throw new IllegalStateException(
						"Target pet must be the last element");
			}
		}

		private void verifySortingEquivalence(Vet vet) {
			List<Specialty> legacy = sortSpecialtiesLegacy(
					specialties);

			List<Specialty> optimized = sortSpecialtiesOptimized(
					specialties);

			List<Specialty> expected = vet.getSpecialties();

			if (!legacy.equals(optimized)
					|| !optimized.equals(expected)) {
				throw new IllegalStateException(
						"Sorting implementations are not equivalent");
			}
		}

	}

	@State(Scope.Thread)
	public static class AddVisitState {

		private Pet freshPet;

		private Visit preparedVisit;

		@Setup(Level.Invocation)
		public void setup() {
			freshPet = new Pet();
			freshPet.setId(1);
			freshPet.setName("Pet-0");

			preparedVisit = new Visit();
			preparedVisit.setDate(LocalDate.of(2026, 1, 1));
			preparedVisit.setDescription("Routine checkup");
		}

	}

	private static Pet findPetLegacy(List<Pet> pets, String name) {
		String normalizedName = name.toLowerCase(Locale.ROOT);

		for (Pet pet : pets) {
			String petName = pet.getName();

			if (petName != null
					&& petName.toLowerCase(Locale.ROOT)
						.equals(normalizedName)) {
				return pet;
			}
		}

		return null;
	}

	private static Pet findPetOptimized(List<Pet> pets, String name) {
		for (Pet pet : pets) {
			String petName = pet.getName();

			if (petName != null
					&& petName.equalsIgnoreCase(name)) {
				return pet;
			}
		}

		return null;
	}

	private static List<Specialty> sortSpecialtiesLegacy(
			List<Specialty> specialties) {

		List<Specialty> result = new ArrayList<>(specialties);

		PropertyComparator.sort(
				result,
				new MutableSortDefinition("name", true, true));

		return result;
	}

	private static List<Specialty> sortSpecialtiesOptimized(
			List<Specialty> specialties) {

		List<Specialty> result = new ArrayList<>(specialties);

		result.sort(
				Comparator.comparing(
						Specialty::getName,
						String.CASE_INSENSITIVE_ORDER));

		return result;
	}

	@Benchmark
	public Pet benchmarkOwnerGetPetLegacyToLowerCase(
			ReadState state) {

		return findPetLegacy(state.pets, state.targetName);
	}

	@Benchmark
	public Pet benchmarkOwnerGetPetEqualsIgnoreCase(
			ReadState state) {

		return findPetOptimized(state.pets, state.targetName);
	}

	@Benchmark
	public List<Specialty> benchmarkVetGetSpecialtiesPropertyComparator(
			ReadState state) {

		return sortSpecialtiesLegacy(state.specialties);
	}

	@Benchmark
	public List<Specialty> benchmarkVetGetSpecialtiesTypedComparator(
			ReadState state) {

		return sortSpecialtiesOptimized(state.specialties);
	}

	@Benchmark
	public Pet benchmarkPetAddVisit(AddVisitState state) {
		state.freshPet.addVisit(state.preparedVisit);

		return state.freshPet;
	}

}