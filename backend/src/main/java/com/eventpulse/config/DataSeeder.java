package com.eventpulse.config;

import com.eventpulse.entity.*;
import com.eventpulse.enums.*;
import com.eventpulse.repository.*;
import com.eventpulse.util.TicketCodeGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final EventSessionRepository sessionRepository;
    private final AnnouncementRepository announcementRepository;
    private final RegistrationRepository registrationRepository;
    private final NotificationRepository notificationRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Value("${app.seed.organizer-email:organizer@eventpulse.io}")
    private String organizerEmail;

    @Value("${app.seed.organizer-password:Organizer@123}")
    private String organizerPassword;

    @Value("${app.seed.participant-email:participant@eventpulse.io}")
    private String participantEmail;

    @Value("${app.seed.participant-password:Participant@123}")
    private String participantPassword;

    public DataSeeder(UserRepository userRepository,
                      EventRepository eventRepository,
                      EventSessionRepository sessionRepository,
                      AnnouncementRepository announcementRepository,
                      RegistrationRepository registrationRepository,
                      NotificationRepository notificationRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.sessionRepository = sessionRepository;
        this.announcementRepository = announcementRepository;
        this.registrationRepository = registrationRepository;
        this.notificationRepository = notificationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled || userRepository.count() > 0) {
            return;
        }

        log.info("Seeding EventPulse initial development data...");

        User organizer = createUser(
            "Aarav Mehta",
            organizerEmail,
            organizerPassword,
            UserRole.ORGANIZER,
            "ACM Student Chapter & Tech Guild",
            "+1 (555) 201-4400",
            "Lead technical coordinator organizing hackathons, engineering summits, and campus workshops."
        );

        User participant = createUser(
            "Priya Nair",
            participantEmail,
            participantPassword,
            UserRole.PARTICIPANT,
            "Department of Computer Science",
            "+1 (555) 340-8812",
            "Full-stack developer passionate about distributed systems, open-source tooling, and hackathons."
        );

        User extraParticipant1 = createUser(
            "Rohan Kulkarni",
            "rohan@eventpulse.io",
            participantPassword,
            UserRole.PARTICIPANT,
            "Robotics & AI Lab",
            null,
            "Embedded systems and ML enthusiast."
        );

        User extraParticipant2 = createUser(
            "Ananya Sharma",
            "ananya@eventpulse.io",
            participantPassword,
            UserRole.PARTICIPANT,
            "Design & Product Collective",
            null,
            "UI/UX designer and frontend engineer."
        );

        Instant now = Instant.now();

        Event hackathon = createEvent(
            organizer,
            "PulseHack 2027: Campus Innovation Sprint",
            "pulsehack-2027",
            "A 36-hour flagship engineering hackathon bringing together student builders, designers, and AI researchers to ship production-ready prototypes across FinTech, Sustainability, and Developer Tooling.",
            EventCategory.HACKATHONS,
            "https://images.unsplash.com/photo-1504384308090-c894fdcc538d?auto=format&fit=crop&w=1400&q=80",
            now.plus(14, ChronoUnit.DAYS),
            now.plus(16, ChronoUnit.DAYS),
            "Innovation Auditorium & Makerspace, Block C",
            EventMode.OFFLINE,
            120,
            now.plus(12, ChronoUnit.DAYS),
            false, true, 2, 4, true,
            List.of(
                new SpeakerInfo("Dr. Vikram Rao", "Principal AI Architect", "CloudScale Systems", "Keynote on agentic workflows and real-time inference."),
                new SpeakerInfo("Meera Iyer", "Staff Product Designer", "Linearity Labs", "Crafting developer-grade interfaces under hackathon constraints.")
            ),
            List.of(
                new SponsorInfo("CloudScale Systems", "Title Sponsor", "https://example.com"),
                new SponsorInfo("DevForge Tools", "Gold Sponsor", "https://example.com")
            ),
            List.of(
                new TrackInfo("AI & Developer Productivity", "Build copilots, code intelligence tools, or automated testing workflows."),
                new TrackInfo("Smart Campus & Civic Tech", "Solve campus logistics, energy efficiency, or accessibility challenges."),
                new TrackInfo("Open Innovation", "Wildcard track for bold hardware or web experiments.")
            ),
            List.of(
                new FaqItem("Who can participate?", "Any enrolled student or community developer can form a team of 2 to 4 members."),
                new FaqItem("Are QR tickets required at check-in?", "Yes, every team member receives an individual QR ticket for badge verification at the venue.")
            )
        );

        Event summit = createEvent(
            organizer,
            "Distributed Systems & Cloud Native Summit",
            "distributed-systems-summit",
            "Deep-dive engineering conference covering PostgreSQL internals, Kubernetes operators, zero-downtime migrations, and high-throughput API architecture.",
            EventCategory.CONFERENCES,
            "https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=1400&q=80",
            now.plus(7, ChronoUnit.DAYS),
            now.plus(7, ChronoUnit.DAYS).plus(8, ChronoUnit.HOURS),
            "Main Convention Hall & Live Stream",
            EventMode.HYBRID,
            200,
            now.plus(6, ChronoUnit.DAYS),
            true, false, 2, 4, true,
            List.of(
                new SpeakerInfo("Siddharth Verma", "Distinguished Engineer", "NetCore", "Designing fault-tolerant consensus systems at scale."),
                new SpeakerInfo("Elena Rostova", "Database Kernel Maintainer", "PgFoundry", "Understanding MVCC and pessimistic row locking in PostgreSQL.")
            ),
            List.of(
                new SponsorInfo("PgFoundry", "Platinum", "https://example.com"),
                new SponsorInfo("NetCore", "Gold", "https://example.com")
            ),
            List.of(
                new TrackInfo("Backend & Databases", "Transactions, indexing strategies, and high availability."),
                new TrackInfo("Platform Engineering", "Observability, CI/CD pipelines, and container orchestration.")
            ),
            List.of(
                new FaqItem("Will session recordings be shared?", "Yes, all registered attendees receive access to slides and recordings within 48 hours.")
            )
        );

        Event workshop = createEvent(
            organizer,
            "Full-Stack React & Spring Boot Intensive",
            "react-spring-intensive",
            "Hands-on technical workshop building production REST APIs with Spring Security, JWT, PostgreSQL transactions, and responsive TypeScript React frontends.",
            EventCategory.WORKSHOPS,
            "https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?auto=format&fit=crop&w=1400&q=80",
            now.plus(5, ChronoUnit.DAYS),
            now.plus(5, ChronoUnit.DAYS).plus(5, ChronoUnit.HOURS),
            "Computing Lab 204, Engineering Wing",
            EventMode.OFFLINE,
            3, // Small capacity intentionally seeded with 3 confirmed seats to demonstrate Waitlist & Promotion easily!
            now.plus(4, ChronoUnit.DAYS),
            true, false, 2, 4, true,
            List.of(
                new SpeakerInfo("Aarav Mehta", "Technical Lead", "EventPulse Guild", "End-to-end architecture from schema to production deployment.")
            ),
            List.of(new SponsorInfo("OpenCampus Initiative", "Community Partner", "https://example.com")),
            List.of(new TrackInfo("Hands-On Lab", "Bring your laptop with Java 17+, Node 20+, and Docker installed.")),
            List.of(new FaqItem("What happens if seats fill up?", "Join the FIFO waitlist. As soon as a participant cancels, the next person in line is promoted automatically with a QR ticket."))
        );

        createEvent(
            organizer,
            "Applied AI & Edge Computing Colloquium",
            "applied-ai-colloquium",
            "Interactive technical symposium exploring quantized local LLMs, computer vision on edge devices, and evaluation frameworks for production AI.",
            EventCategory.TECHNOLOGY,
            "https://images.unsplash.com/photo-1485827404703-89b55fcc595e?auto=format&fit=crop&w=1400&q=80",
            now.plus(21, ChronoUnit.DAYS),
            now.plus(21, ChronoUnit.DAYS).plus(6, ChronoUnit.HOURS),
            "Virtual Stage (Zoom + Discord)",
            EventMode.ONLINE,
            300,
            now.plus(20, ChronoUnit.DAYS),
            true, true, 2, 3, true,
            List.of(new SpeakerInfo("Dr. Kavita Krishnan", "Research Scientist", "VisionAI Lab", "Deploying multimodal models under tight latency budgets.")),
            List.of(new SponsorInfo("VisionAI Lab", "Research Partner", "https://example.com")),
            List.of(new TrackInfo("Inference Optimization", "Quantization, KV-cache tuning, and batching.")),
            List.of(new FaqItem("Is it free to attend?", "Yes, online admission is free with prior registration."))
        );

        createEvent(
            organizer,
            "Autumn Acoustic & Indie Arts Night",
            "autumn-indie-arts-night",
            "An evening showcase of student acoustic bands, spoken-word performances, digital art projections, and live stage collaborations.",
            EventCategory.CULTURAL,
            "https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=1400&q=80",
            now.plus(10, ChronoUnit.DAYS),
            now.plus(10, ChronoUnit.DAYS).plus(4, ChronoUnit.HOURS),
            "Open Air Amphitheatre",
            EventMode.OFFLINE,
            250,
            now.plus(9, ChronoUnit.DAYS),
            true, false, 2, 4, false,
            List.of(new SpeakerInfo("Campus Music Collective", "Featured Ensemble", "Arts Society", "Live 90-minute acoustic and indie set.")),
            List.of(),
            List.of(new TrackInfo("Main Stage", "Live music, lighting showcase, and poetry.")),
            List.of(new FaqItem("Can guests attend?", "Valid EventPulse QR ticket is required at the amphitheatre gate."))
        );

        createEvent(
            organizer,
            "Inter-Collegiate Strategy & Esports Cup",
            "inter-collegiate-esports-cup",
            "Competitive 5v5 tournament and campus athletics combine featuring bracket qualifiers, live casting, and team strategy clinics.",
            EventCategory.SPORTS,
            "https://images.unsplash.com/photo-1542751371-adc38448a05e?auto=format&fit=crop&w=1400&q=80",
            now.plus(18, ChronoUnit.DAYS),
            now.plus(19, ChronoUnit.DAYS),
            "Indoor Sports Arena & Arena Stream",
            EventMode.HYBRID,
            80,
            now.plus(16, ChronoUnit.DAYS),
            false, true, 2, 5, false,
            List.of(),
            List.of(new SponsorInfo("Pulse Athletics", "Gear Partner", "https://example.com")),
            List.of(new TrackInfo("Knockout Brackets", "Double-elimination tournament format.")),
            List.of(new FaqItem("Do all team members need accounts?", "Only the team captain submits the registration, and individual QR tickets are generated for every roster member."))
        );

        // Schedule sessions for Summit and Hackathon
        createSession(summit, "Opening Keynote: Designing Resilient Systems", "Exploring real-world outages and architectural safeguards.", "Siddharth Verma",
            summit.getStartDateTime().plus(30, ChronoUnit.MINUTES), summit.getStartDateTime().plus(90, ChronoUnit.MINUTES), "Auditorium A", "Keynote");
        createSession(summit, "PostgreSQL Concurrency & Pessimistic Locking", "Deep dive into SELECT FOR UPDATE and transactional queue fairness.", "Elena Rostova",
            summit.getStartDateTime().plus(2, ChronoUnit.HOURS), summit.getStartDateTime().plus(3, ChronoUnit.HOURS), "Auditorium A", "Backend & Databases");
        createSession(summit, "Zero-Downtime Kubernetes Deployments", "Blue-green rollouts, health probes, and graceful shutdowns.", "Aarav Mehta",
            summit.getStartDateTime().plus(4, ChronoUnit.HOURS), summit.getStartDateTime().plus(5, ChronoUnit.HOURS), "Room 102", "Platform Engineering");

        createSession(hackathon, "Opening Ceremony & Track Reveal", "Team check-in, sponsor problem statements, and rules briefing.", "Aarav Mehta",
            hackathon.getStartDateTime().plus(30, ChronoUnit.MINUTES), hackathon.getStartDateTime().plus(90, ChronoUnit.MINUTES), "Innovation Auditorium", "General");
        createSession(hackathon, "UI/UX Sprint Clinic", "Rapid design systems for hackathon demos.", "Meera Iyer",
            hackathon.getStartDateTime().plus(3, ChronoUnit.HOURS), hackathon.getStartDateTime().plus(4, ChronoUnit.HOURS), "Studio B", "Design");

        // Announcements
        createAnnouncement(summit, "Check-in Gates Open at 8:30 AM",
            "Please keep your EventPulse QR ticket ready on your phone or downloaded PNG for fast badge scanning at the main foyer.", true);
        createAnnouncement(hackathon, "Hardware Kits & Cloud Credits Ready",
            "Each confirmed team captain can collect cloud credits at the registration desk right after opening check-in.", true);
        createAnnouncement(workshop, "Workshop Capacity & Waitlist Policy",
            "Due to limited lab workstations, this intensive has 3 seats. Waitlisted participants are promoted automatically in FIFO order if a seat opens.", true);

        // Sample registrations so dashboards & analytics immediately show real database activity
        // 1. Participant Priya registered for Summit (with check-in ticket ready)
        createSampleIndividualReg(summit, participant, RegistrationStatus.REGISTERED);
        // 2. Participant Priya registered as Team Captain for PulseHack
        createSampleTeamReg(hackathon, participant, "Quantum Pulse", List.of(
            new String[]{"Priya Nair", participant.getEmail()},
            new String[]{"Rohan Kulkarni", extraParticipant1.getEmail()},
            new String[]{"Ananya Sharma", extraParticipant2.getEmail()}
        ), RegistrationStatus.REGISTERED);

        // 3. Fill all 3 seats of the Intensive Workshop so waitlist can be demonstrated immediately!
        createSampleIndividualReg(workshop, extraParticipant1, RegistrationStatus.REGISTERED);
        createSampleIndividualReg(workshop, extraParticipant2, RegistrationStatus.REGISTERED);
        createSampleIndividualReg(workshop, participant, RegistrationStatus.REGISTERED);

        log.info("EventPulse seed data ready. Demo organizer: {}, Demo participant: {}", organizerEmail, participantEmail);
    }

    private User createUser(String name, String email, String password, UserRole role,
                            String org, String phone, String bio) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email.toLowerCase());
        u.setPasswordHash(passwordEncoder.encode(password));
        u.setRole(role);
        u.setOrganization(org);
        u.setPhone(phone);
        u.setBio(bio);
        return userRepository.save(u);
    }

    private Event createEvent(User organizer, String name, String slug, String desc, EventCategory cat,
                              String bannerUrl, Instant start, Instant end, String venue, EventMode mode,
                              int maxParticipants, Instant deadline, boolean allowInd, boolean allowTeam,
                              int minTeam, int maxTeam, boolean featured,
                              List<SpeakerInfo> speakers, List<SponsorInfo> sponsors,
                              List<TrackInfo> tracks, List<FaqItem> faqs) {
        Event e = new Event();
        e.setOrganizer(organizer);
        e.setName(name);
        e.setSlug(slug);
        e.setDescription(desc);
        e.setCategory(cat);
        e.setBannerUrl(bannerUrl);
        e.setStartDateTime(start);
        e.setEndDateTime(end);
        e.setVenue(venue);
        e.setEventMode(mode);
        e.setMaxParticipants(maxParticipants);
        e.setRegistrationDeadline(deadline);
        e.setAllowIndividual(allowInd);
        e.setAllowTeam(allowTeam);
        e.setMinTeamSize(minTeam);
        e.setMaxTeamSize(maxTeam);
        e.setStatus(EventStatus.PUBLISHED);
        e.setFeatured(featured);
        e.setSpeakers(speakers);
        e.setSponsors(sponsors);
        e.setTracks(tracks);
        e.setFaqs(faqs);
        return eventRepository.save(e);
    }

    private void createSession(Event event, String title, String desc, String speaker,
                               Instant start, Instant end, String venue, String track) {
        EventSession s = new EventSession();
        s.setEvent(event);
        s.setTitle(title);
        s.setDescription(desc);
        s.setSpeakerName(speaker);
        s.setStartTime(start);
        s.setEndTime(end);
        s.setVenue(venue);
        s.setTrackCategory(track);
        sessionRepository.save(s);
    }

    private void createAnnouncement(Event event, String title, String message, boolean published) {
        Announcement a = new Announcement();
        a.setEvent(event);
        a.setTitle(title);
        a.setMessage(message);
        a.setPublished(published);
        a.setPublishedAt(published ? Instant.now() : null);
        announcementRepository.save(a);
    }

    private void createSampleIndividualReg(Event event, User user, RegistrationStatus status) {
        Registration r = new Registration();
        r.setEvent(event);
        r.setUser(user);
        r.setRegistrationType(RegistrationType.INDIVIDUAL);
        r.setStatus(status);
        RegistrationAttendee a = new RegistrationAttendee();
        a.setFullName(user.getFullName());
        a.setEmail(user.getEmail());
        a.setTicketCode(status == RegistrationStatus.REGISTERED ? TicketCodeGenerator.generate() : null);
        r.addAttendee(a);
        registrationRepository.save(r);

        Notification n = new Notification();
        n.setUser(user);
        n.setEvent(event);
        n.setTitle("Registration Confirmed: " + event.getName());
        n.setMessage("Your QR ticket for \"" + event.getName() + "\" is ready.");
        n.setType(NotificationType.REGISTRATION_CONFIRMED);
        notificationRepository.save(n);
    }

    private void createSampleTeamReg(Event event, User captain, String teamName, List<String[]> members, RegistrationStatus status) {
        Registration r = new Registration();
        r.setEvent(event);
        r.setUser(captain);
        r.setRegistrationType(RegistrationType.TEAM);
        r.setTeamName(teamName);
        r.setStatus(status);
        for (String[] m : members) {
            RegistrationAttendee a = new RegistrationAttendee();
            a.setFullName(m[0]);
            a.setEmail(m[1]);
            a.setTicketCode(status == RegistrationStatus.REGISTERED ? TicketCodeGenerator.generate() : null);
            r.addAttendee(a);
        }
        registrationRepository.save(r);

        Notification n = new Notification();
        n.setUser(captain);
        n.setEvent(event);
        n.setTitle("Team Confirmed: " + teamName);
        n.setMessage("Team \"" + teamName + "\" is confirmed for \"" + event.getName() + "\" with " + members.size() + " QR tickets.");
        n.setType(NotificationType.REGISTRATION_CONFIRMED);
        notificationRepository.save(n);
    }
}
