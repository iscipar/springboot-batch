package com.batch.springboot_batch.poi;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.extensions.excel.mapping.BeanWrapperRowMapper;
import org.springframework.batch.extensions.excel.poi.PoiItemReader;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import com.batch.springboot_batch.jpa.entity.Employee;
import com.batch.springboot_batch.jpa.repository.EmployeeRepository;

@Configuration
public class PoiReader {

    @Value("${excel.file.path}")
    private String filePath;

    private final JobRepository jobRepository;

    private final PlatformTransactionManager transactionManager;

    private final EmployeeRepository employeeRepository;

    public PoiReader(JobRepository jobRepository, EmployeeRepository employeeRepository,
            PlatformTransactionManager transactionManager) {
        this.jobRepository = jobRepository;
        this.transactionManager = transactionManager;
        this.employeeRepository = employeeRepository;
    }

    @Bean
    public ItemReader<Employee> employeeReader() {
        PoiItemReader<Employee> reader = new PoiItemReader<>();
        reader.setResource(new ClassPathResource(filePath));
        reader.setLinesToSkip(1);
        reader.setRowMapper(new BeanWrapperRowMapper<Employee>() {
            {
                setTargetType(Employee.class);
            }
        });
        reader.setName("employeeReader");
        return reader;
    }

    @Bean
    public ItemProcessor<Employee, Employee> processor() {
        return employee -> {
            employee.setName(employee.getName().toUpperCase());
            System.out.println("Name: " + employee.getName() + ", Department: " + employee.getDepartment());
            return employee;
        };
    }

    @Bean
    public ItemWriter<Employee> employeeWriter() {
        return items -> {
            for (Employee employee : items) {
                employeeRepository.save(employee);
                System.out.println("Employee saved: " + employee.getName());
            }
        };
    }

    @Bean
    public Step chunkProcessingStep() {
        var builder = new StepBuilder("chunkProcessingStep", jobRepository);
        return builder
                .<Employee, Employee>chunk(1, transactionManager)
                .reader(employeeReader())
                .processor(processor())
                .writer(employeeWriter())
                .allowStartIfComplete(true)
                .build();
    }

    @Bean
    Job importUserJob(Step step1) {
        var builder = new JobBuilder("importUserJob", jobRepository);
        return builder
                .incrementer(new RunIdIncrementer())
                .start(step1)
                .build();
    }
}
