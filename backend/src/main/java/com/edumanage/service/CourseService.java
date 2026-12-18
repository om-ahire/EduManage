package com.edumanage.service;

import com.edumanage.domain.Course;
import com.edumanage.dto.CourseDtos.CourseRequest;
import com.edumanage.dto.CourseDtos.CourseResponse;
import com.edumanage.exception.ApiException;
import com.edumanage.repository.CourseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseRepository courseRepository;

    public CourseService(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses() {
        return courseRepository.findAllByOrderByCodeAsc().stream()
                .map(CourseResponse::from)
                .toList();
    }

    @Transactional
    public CourseResponse createCourse(CourseRequest request) {
        String code = request.code().trim().toUpperCase();
        if (courseRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Course code already exists: " + code);
        }
        Course course = new Course();
        course.setCode(code);
        course.setTitle(request.title().trim());
        course.setDescription(request.description() != null ? request.description().trim() : null);
        course.setDurationWeeks(request.durationWeeks());
        course.setActive(request.active() == null || request.active());
        return CourseResponse.from(courseRepository.save(course));
    }

    @Transactional
    public CourseResponse updateCourse(Long id, CourseRequest request) {
        Course course = findEntity(id);
        String code = request.code().trim().toUpperCase();
        if (!course.getCode().equalsIgnoreCase(code) && courseRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("Course code already exists: " + code);
        }
        course.setCode(code);
        course.setTitle(request.title().trim());
        course.setDescription(request.description() != null ? request.description().trim() : null);
        course.setDurationWeeks(request.durationWeeks());
        if (request.active() != null) {
            course.setActive(request.active());
        }
        return CourseResponse.from(courseRepository.save(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = findEntity(id);
        courseRepository.delete(course);
    }

    @Transactional(readOnly = true)
    public Course findEntity(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Course not found with id: " + id));
    }
}
