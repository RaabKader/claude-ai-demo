package com.example.claudeaidemo.service;

import com.example.claudeaidemo.dto.PageResponse;
import com.example.claudeaidemo.dto.PersonDto;
import com.example.claudeaidemo.dto.PersonRequest;
import com.example.claudeaidemo.dto.PersonSearchCriteria;
import com.example.claudeaidemo.entity.Address;
import com.example.claudeaidemo.entity.JobFunction;
import com.example.claudeaidemo.entity.Person;
import com.example.claudeaidemo.exception.ResourceNotFoundException;
import com.example.claudeaidemo.mapper.PersonMapper;
import com.example.claudeaidemo.repository.AddressRepository;
import com.example.claudeaidemo.repository.JobFunctionRepository;
import com.example.claudeaidemo.repository.PersonRepository;
import com.example.claudeaidemo.repository.PersonSpecifications;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PersonService {

    private final PersonRepository personRepository;
    private final AddressRepository addressRepository;
    private final JobFunctionRepository jobFunctionRepository;
    private final PersonMapper personMapper;

    public PersonService(PersonRepository personRepository,
                         AddressRepository addressRepository,
                         JobFunctionRepository jobFunctionRepository,
                         PersonMapper personMapper) {
        this.personRepository = personRepository;
        this.addressRepository = addressRepository;
        this.jobFunctionRepository = jobFunctionRepository;
        this.personMapper = personMapper;
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonDto> findAll(Pageable pageable) {
        // Passing a null Specification applies no filtering while still routing through the
        // entity-graph-enabled findAll override, keeping the to-one associations eager-fetched
        // and avoiding the N+1 that mapping each row would otherwise trigger.
        return PageResponse.from(
                personRepository.findAll((Specification<Person>) null, pageable)
                        .map(personMapper::toDto)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<PersonDto> search(PersonSearchCriteria criteria, Pageable pageable) {
        return PageResponse.from(
                personRepository.findAll(PersonSpecifications.matching(criteria), pageable)
                        .map(personMapper::toDto)
        );
    }

    @Transactional(readOnly = true)
    public PersonDto findById(Long id) {
        return personMapper.toDto(getOrThrow(id));
    }

    public PersonDto create(PersonRequest request) {
        Person person = new Person();
        applyRequest(person, request);
        return personMapper.toDto(personRepository.save(person));
    }

    public PersonDto update(Long id, PersonRequest request) {
        Person person = getOrThrow(id);
        applyRequest(person, request);
        return personMapper.toDto(personRepository.save(person));
    }

    public void delete(Long id) {
        getOrThrow(id);
        personRepository.deleteById(id);
    }

    private void applyRequest(Person person, PersonRequest request) {
        person.setFirstName(request.firstName());
        person.setLastName(request.lastName());
        person.setEmail(request.email());
        person.setPhone(request.phone());

        Address address = addressRepository.findById(request.addressId())
                .orElseThrow(() -> new ResourceNotFoundException("Address", request.addressId()));
        JobFunction function = jobFunctionRepository.findById(request.functionId())
                .orElseThrow(() -> new ResourceNotFoundException("JobFunction", request.functionId()));

        person.setAddress(address);
        person.setFunction(function);
    }

    private Person getOrThrow(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Person", id));
    }
}
