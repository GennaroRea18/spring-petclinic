package org.springframework.samples.petclinic.benchmarks;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import org.springframework.samples.petclinic.model.NamedEntity;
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
@State(Scope.Thread)
@DynamicHalt(model = "oscnn")
public class PetClinicDomainBenchmark {

private Owner owner;

private Vet vet;

private List<Specialty> unsortedSpecialties;

private Pet freshPet;

private Visit preparedVisit;

@Setup(Level.Iteration)
public void setupIteration() {
owner = new Owner();
for (int i = 0; i < 100; i++) {
Pet p = new Pet();
p.setId(i + 1);
p.setName("Pet-" + i);
owner.addPet(p);
}

vet = new Vet();
unsortedSpecialties = new ArrayList<>();
for (int i = 0; i < 20; i++) {
Specialty s = new Specialty();
s.setId(i + 1);
s.setName("Specialty-" + (20 - i));
vet.addSpecialty(s);
unsortedSpecialties.add(s);
}
}

@Setup(Level.Invocation)
public void setupInvocation() {
freshPet = new Pet();
freshPet.setId(1);
freshPet.setName("Pet-0");

preparedVisit = new Visit();
preparedVisit.setDate(LocalDate.of(2026, 1, 1));
preparedVisit.setDescription("Routine checkup");
}

@Benchmark
public Pet benchmarkOwnerGetPetLegacyToLowerCase() {
String target = "pet-99";
for (Pet pet : owner.getPets()) {
String compName = pet.getName();
if (compName != null && compName.toLowerCase().equals(target)) {
return pet;
}
}
return null;
}

@Benchmark
public Pet benchmarkOwnerGetPetEqualsIgnoreCase() {
return owner.getPet("pet-99", false);
}

@Benchmark
public List<Specialty> benchmarkVetGetSpecialtiesPropertyComparator() {
List<Specialty> result = new ArrayList<>(unsortedSpecialties);
PropertyComparator.sort(result, new MutableSortDefinition("name", true, true));
return result;
}

@Benchmark
public List<Specialty> benchmarkVetGetSpecialtiesTypedComparator() {
return vet.getSpecialties();
}

@Benchmark
public Pet benchmarkPetAddVisit() {
freshPet.addVisit(preparedVisit);
return freshPet;
}

}
