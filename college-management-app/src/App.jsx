 
import { useEffect, useState } from "react";

import {
  LayoutDashboard,
  UserRound,
  CalendarCheck,
  Wallet,
  GraduationCap,
  Library,
  Bell,
  Search,
  Settings,
  LogOut,
  Menu,
  BookOpen,
  Clock,
  ArrowUpRight,
  TrendingUp,
  CalendarDays,
  CreditCard,
  CircleCheck,
  ChevronRight,
  MapPin,
  FileText,
  ArrowLeft,
  AlertTriangle,
  RefreshCw,
} from "lucide-react";

import { sendLog } from "./services/logger";
import "./App.css";

// SIDEBAR NAVIGATION
const navigation = [
  { name: "Dashboard", icon: LayoutDashboard },
  { name: "My Profile", icon: UserRound },
  { name: "Attendance", icon: CalendarCheck },
  { name: "Fee Management", icon: Wallet },
  { name: "Examinations", icon: GraduationCap },
  { name: "Library", icon: Library },
];

const announcements = [
  {
    category: "ACADEMIC",
    title: "Internal Assessment Examination Schedule Released",
    date: "30 November 2026",
    color: "purple",
  },
  {
    category: "GENERAL",
    title: "College Technical Fest registrations are now open",
    date: "29 November 2026",
    color: "blue",
  },
  {
    category: "IMPORTANT",
    title: "Last date for semester fee payment approaching",
    date: "28 November 2026",
    color: "orange",
  },
];

const examinations = [
  {
    subject: "Database Management Systems",
    code: "CSBS302",
    date: "04 Dec 2026",
    time: "10:00 AM – 1:00 PM",
  },
  {
    subject: "Operating Systems",
    code: "CSBS304",
    date: "08 Dec 2026",
    time: "10:00 AM – 1:00 PM",
  },
  {
    subject: "Computer Networks",
    code: "CSBS306",
    date: "11 Dec 2026",
    time: "2:00 PM – 5:00 PM",
  },
];

const attendanceData = [
  ["Java Programming", 92],
  ["Database Management", 88],
  ["Operating Systems", 84],
  ["Computer Networks", 86],
];

function App() {
  const [activePage, setActivePage] = useState("Dashboard");
  const [loading, setLoading] = useState(false);

  // INITIAL DASHBOARD LOG
  useEffect(() => {
    sendLog("INFO", "Student dashboard accessed");
  }, []);

  // NAVIGATION
  const handleNavigation = (name) => {
    setActivePage(name);

    sendLog("INFO", `Student accessed ${name} module`);
  };

  // FAILURE SIMULATORS
  const simulateAttendanceFailure = async () => {
    setLoading(true);

    await sendLog(
      "ERROR",
      "Attendance database connection timeout while retrieving student attendance"
    );

    setLoading(false);

    alert(
      "Demo failure triggered!\nAttendance database connection timeout."
    );
  };

  const simulatePaymentFailure = async () => {
    setLoading(true);

    await sendLog(
      "CRITICAL",
      "Fee payment transaction failed repeatedly due to payment database connection failure"
    );

    setLoading(false);

    alert(
      "Demo failure triggered!\nFee payment transaction failure."
    );
  };

  const simulateLoginFailures = async () => {
    setLoading(true);

    for (let i = 1; i <= 5; i++) {
      await sendLog(
        "WARNING",
        `Failed student login attempt ${i}: Invalid credentials`
      );
    }

    setLoading(false);

    alert("Demo scenario triggered!\n5 failed login attempts recorded.");
  };

  const simulateLibraryFailure = async () => {
    setLoading(true);

    await sendLog(
      "ERROR",
      "Library service unavailable: Database connection refused"
    );

    setLoading(false);

    alert(
      "Demo failure triggered!\nLibrary service unavailable."
    );
  };

  // REUSABLE ATTENDANCE COMPONENT
  const AttendanceDetails = () => (
    <>
      <div className="section-heading">
        <div>
          <h3>Attendance Details</h3>
          <p>Semester attendance summary</p>
        </div>

        <span className="attendance-badge">87.5% Overall</span>
      </div>

      <div className="attendance-subjects">
        {attendanceData.map(([subject, percentage]) => (
          <div className="attendance-row" key={subject}>
            <div className="attendance-label">
              <span>{subject}</span>
              <strong>{percentage}%</strong>
            </div>

            <div className="progress-track">
              <div
                className="progress-fill purple-fill"
                style={{ width: `${percentage}%` }}
              />
            </div>
          </div>
        ))}
      </div>
    </>
  );

  // MODULE SCREEN
  const renderModule = () => {
    switch (activePage) {
      case "Attendance":
        return (
          <section className="content-card module-card">
            <AttendanceDetails />
          </section>
        );

      case "My Profile":
        return (
          <section className="content-card module-card">
            <div className="section-heading">
              <div>
                <h3>Student Profile</h3>
                <p>Your academic and personal information</p>
              </div>
              <UserRound size={24} />
            </div>

            <div className="profile-details-grid">
              <div>
                <span>STUDENT NAME</span>
                <strong>Demo Student</strong>
              </div>

              <div>
                <span>ROLL NUMBER</span>
                <strong>DEMO-CSBS-001</strong>
              </div>

              <div>
                <span>DEPARTMENT</span>
                <strong>Computer Science and Business Systems</strong>
              </div>

              <div>
                <span>YEAR</span>
                <strong>III Year</strong>
              </div>

              <div>
                <span>SEMESTER</span>
                <strong>II Semester</strong>
              </div>

              <div>
                <span>ACADEMIC YEAR</span>
                <strong>2026–27</strong>
              </div>

              <div>
                <span>CGPA</span>
                <strong>8.94 / 10</strong>
              </div>

              <div>
                <span>COLLEGE</span>
                <strong>CVR College of Engineering</strong>
              </div>
            </div>
          </section>
        );

      case "Fee Management":
        return (
          <section className="content-card module-card">
            <div className="section-heading">
              <div>
                <h3>Fee Management</h3>
                <p>Semester fee and payment information</p>
              </div>

              <CreditCard size={24} />
            </div>

            <div className="stats-grid">
              <div className="stat-card">
                <span>FEE STATUS</span>
                <h2>Paid</h2>
                <span className="status-paid">
                  <CircleCheck size={14} /> Completed
                </span>
              </div>

              <div className="stat-card">
                <span>SEMESTER</span>
                <h2>III-II</h2>
                <span>Academic Year 2026–27</span>
              </div>
            </div>

            <p style={{ marginTop: "24px" }}>
              Your current semester fee payment has been completed.
            </p>
          </section>
        );

      case "Examinations":
        return (
          <section className="content-card module-card">
            <div className="section-heading">
              <div>
                <h3>Examination Timetable</h3>
                <p>Upcoming semester examinations</p>
              </div>

              <FileText size={24} />
            </div>

            <div className="exam-list">
              {examinations.map((exam) => (
                <div className="exam-item" key={exam.code}>
                  <div className="exam-date">
                    <span>{exam.date.split(" ")[1]}</span>
                    <strong>{exam.date.split(" ")[0]}</strong>
                  </div>

                  <div className="exam-info">
                    <h4>{exam.subject}</h4>
                    <span>{exam.code}</span>
                    <p>
                      <Clock size={14} />
                      {exam.time}
                    </p>
                  </div>

                  <ChevronRight size={18} />
                </div>
              ))}
            </div>
          </section>
        );

      case "Library":
        return (
          <section className="content-card module-card">
            <div className="section-heading">
              <div>
                <h3>College Library</h3>
                <p>Library services and book information</p>
              </div>

              <Library size={24} />
            </div>

            <div className="stats-grid">
              <div className="stat-card">
                <span>AVAILABLE BOOKS</span>
                <h2>1,250</h2>
              </div>

              <div className="stat-card">
                <span>BOOKS ISSUED</span>
                <h2>320</h2>
              </div>

              <div className="stat-card">
                <span>ACTIVE MEMBERS</span>
                <h2>850</h2>
              </div>
            </div>

            <p style={{ marginTop: "24px" }}>
              Welcome to the CVR College Library portal.
            </p>
          </section>
        );

      case "Settings":
        return (
          <section className="content-card module-card">
            <h3>Settings</h3>
            <p>CampusConnect demo application settings.</p>
          </section>
        );

      case "Help":
        return (
          <section className="content-card module-card">
            <h3>Student Help Centre</h3>
            <p>Contact the college administration for assistance.</p>
            <p>Email: support@cvr.ac.in</p>
          </section>
        );

      case "Notifications":
      case "Announcements":
        return (
          <section className="content-card module-card">
            <h3>{activePage}</h3>

            {announcements.map((item) => (
              <div
                className="announcement-item"
                key={item.title}
                style={{ marginTop: "20px" }}
              >
                <div className={`announcement-marker ${item.color}`} />

                <div className="announcement-content">
                  <span className={`announcement-category ${item.color}`}>
                    {item.category}
                  </span>

                  <h4>{item.title}</h4>
                  <p>{item.date}</p>
                </div>
              </div>
            ))}
          </section>
        );

      default:
        return (
          <section className="content-card module-card">
            <h3>{activePage}</h3>
            <p>This module is available in demo mode.</p>
          </section>
        );
    }
  };

  return (
    <div className="campus-app">

      {/* SIDEBAR */}
      <aside className="sidebar">

        <div className="brand">
          <div className="brand-icon">
            <GraduationCap size={25} />
          </div>

          <div>
            <h2>CampusConnect</h2>
            <span>CVR COLLEGE OF ENGINEERING</span>
          </div>
        </div>

        <div className="sidebar-label">MAIN MENU</div>

        <nav className="navigation">
          {navigation.map((item) => {
            const Icon = item.icon;

            return (
              <button
                key={item.name}
                className={`nav-item ${
                  activePage === item.name ? "active" : ""
                }`}
                onClick={() => handleNavigation(item.name)}
              >
                <Icon size={19} />

                <span>{item.name}</span>

                {item.name === "Attendance" && (
                  <span className="nav-indicator" />
                )}
              </button>
            );
          })}
        </nav>

        <div className="sidebar-bottom">

          <div className="help-card">
            <div className="help-icon">
              <BookOpen size={20} />
            </div>

            <h4>Need assistance?</h4>

            <p>
              Contact the college administration for support.
            </p>

            <button onClick={() => handleNavigation("Help")}>
              Get Help <ArrowUpRight size={15} />
            </button>
          </div>

          <button
            className={`nav-item ${
              activePage === "Settings" ? "active" : ""
            }`}
            onClick={() => handleNavigation("Settings")}
          >
            <Settings size={19} />
            <span>Settings</span>
          </button>

          <button
            className="nav-item logout"
            onClick={() => {
              sendLog("INFO", "Student signed out");
              alert("Demo sign-out event recorded.");
            }}
          >
            <LogOut size={19} />
            <span>Sign Out</span>
          </button>

          <div className="sidebar-footer">
            <span>CampusConnect v1.0</span>
            <span>© 2026 CVRCE</span>
          </div>

        </div>
      </aside>

      {/* MAIN CONTENT */}
      <main className="main-content">

        {/* TOPBAR */}
        <header className="topbar">

          <div className="mobile-brand">
            <Menu size={22} />
            <strong>CampusConnect</strong>
          </div>

          <div className="breadcrumb">
            Student Portal
            <ChevronRight size={15} />
            {activePage}
          </div>

          <div className="topbar-right">

            <div className="search-box">
              <Search size={17} />
              <input placeholder="Search anything..." />
              <span>⌘ K</span>
            </div>

            <button
              className="notification-button"
              onClick={() => handleNavigation("Notifications")}
            >
              <Bell size={20} />
              <span />
            </button>

            <div className="top-profile">
              <div className="avatar">DS</div>

              <div>
                <strong>Demo Student</strong>
                <span>Student</span>
              </div>
            </div>

          </div>
        </header>

        {/* PAGE CONTENT */}
        <div className="dashboard-container">

          {activePage === "Dashboard" ? (

            <>
              {/* WELCOME */}
              <section className="welcome-section">

                <div>
                  <div className="welcome-tag">
                    <span className="live-dot" />
                    STUDENT PORTAL
                  </div>

                  <h1>Welcome, Student! 👋</h1>

                  <p>
                    Here's what's happening with your academics today.
                  </p>
                </div>

                <div className="welcome-date">
                  <CalendarDays size={18} />
                  Monday, November 30, 2026
                </div>

              </section>

              {/* PROFILE STRIP */}
              <section className="profile-strip">

                <div className="student-avatar">DS</div>

                <div className="student-details">
                  <h3>Demo Student</h3>
                  <p>Computer Science and Business Systems</p>
                  <span>III Year · II Semester · 2026–27</span>
                </div>

                <div className="profile-divider" />

                <div className="profile-meta">
                  <span>ROLL NUMBER</span>
                  <strong>DEMO-CSBS-001</strong>
                </div>

                <div className="profile-meta">
                  <span>DEPARTMENT</span>
                  <strong>CSBS</strong>
                </div>

                <button
                  className="profile-action"
                  onClick={() => handleNavigation("My Profile")}
                >
                  View Profile <ArrowUpRight size={16} />
                </button>

              </section>

              {/* STATISTICS */}
              <section className="stats-grid">

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Attendance</span>
                    <div className="stat-icon purple">
                      <CalendarCheck size={21} />
                    </div>
                  </div>

                  <h2>87.5%</h2>

                  <div className="progress-track">
                    <div
                      className="progress-fill purple-fill"
                      style={{ width: "87.5%" }}
                    />
                  </div>

                  <div className="stat-footer">
                    <span>Good standing</span>
                    <span className="positive">+2.4%</span>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Current CGPA</span>
                    <div className="stat-icon blue">
                      <GraduationCap size={21} />
                    </div>
                  </div>

                  <h2>
                    8.94<span className="stat-small"> / 10</span>
                  </h2>

                  <div className="stat-footer">
                    <span>Academic performance</span>
                    <span className="positive">
                      <TrendingUp size={14} /> Excellent
                    </span>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Fee Status</span>
                    <div className="stat-icon green">
                      <Wallet size={21} />
                    </div>
                  </div>

                  <h2>Paid</h2>

                  <div className="stat-footer">
                    <span>Current semester</span>
                    <span className="status-paid">
                      <CircleCheck size={14} /> Completed
                    </span>
                  </div>
                </div>

                <div className="stat-card">
                  <div className="stat-top">
                    <span>Upcoming Exams</span>
                    <div className="stat-icon orange">
                      <FileText size={21} />
                    </div>
                  </div>

                  <h2>03</h2>

                  <div className="stat-footer">
                    <span>Next examination</span>
                    <span className="exam-highlight">04 Dec 2026</span>
                  </div>
                </div>

              </section>

              {/* EXAMINATIONS AND ANNOUNCEMENTS */}
              <section className="content-grid">

                <div className="content-card examinations-card">

                  <div className="section-heading">
                    <div>
                      <h3>Upcoming Examinations</h3>
                      <p>Your examination timetable</p>
                    </div>

                    <button
                      className="text-button"
                      onClick={() => handleNavigation("Examinations")}
                    >
                      Full Schedule <ArrowUpRight size={15} />
                    </button>
                  </div>

                  <div className="exam-list">
                    {examinations.map((exam) => (
                      <div className="exam-item" key={exam.code}>

                        <div className="exam-date">
                          <span>{exam.date.split(" ")[1]}</span>
                          <strong>{exam.date.split(" ")[0]}</strong>
                        </div>

                        <div className="exam-info">
                          <h4>{exam.subject}</h4>
                          <span>{exam.code}</span>
                          <p>
                            <Clock size={14} />
                            {exam.time}
                          </p>
                        </div>

                        <ChevronRight
                          size={18}
                          className="exam-arrow"
                        />

                      </div>
                    ))}
                  </div>

                  <div className="exam-footer">
                    <CalendarDays size={17} />
                    Examination timetable · December 2026
                  </div>

                </div>

                <div className="content-card announcements-card">

                  <div className="section-heading">
                    <div>
                      <h3>Announcements</h3>
                      <p>Latest college updates</p>
                    </div>

                    <button
                      className="icon-button"
                      onClick={() => handleNavigation("Announcements")}
                    >
                      <ArrowUpRight size={18} />
                    </button>
                  </div>

                  <div className="announcement-list">
                    {announcements.map((item) => (
                      <div
                        className="announcement-item"
                        key={item.title}
                      >
                        <div
                          className={`announcement-marker ${item.color}`}
                        />

                        <div className="announcement-content">
                          <span
                            className={`announcement-category ${item.color}`}
                          >
                            {item.category}
                          </span>

                          <h4>{item.title}</h4>
                          <p>{item.date}</p>
                        </div>
                      </div>
                    ))}
                  </div>

                  <button
                    className="all-announcements"
                    onClick={() => handleNavigation("Announcements")}
                  >
                    View all announcements
                    <ArrowUpRight size={15} />
                  </button>

                </div>

              </section>

              {/* ATTENDANCE AND QUICK ACCESS */}
              <section className="bottom-grid">

                <div className="content-card attendance-card">

                  <div className="section-heading">
                    <div>
                      <h3>Attendance Overview</h3>
                      <p>Semester attendance summary</p>
                    </div>

                    <span className="attendance-badge">
                      87.5% Overall
                    </span>
                  </div>

                  <div className="attendance-subjects">
                    {attendanceData.map(([subject, percentage]) => (
                      <div className="attendance-row" key={subject}>

                        <div className="attendance-label">
                          <span>{subject}</span>
                          <strong>{percentage}%</strong>
                        </div>

                        <div className="progress-track">
                          <div
                            className="progress-fill purple-fill"
                            style={{ width: `${percentage}%` }}
                          />
                        </div>

                      </div>
                    ))}
                  </div>

                  <button
                    className="text-button"
                    onClick={() => handleNavigation("Attendance")}
                  >
                    Detailed Attendance
                    <ChevronRight size={16} />
                  </button>

                </div>

                <div className="content-card quick-actions">

                  <div className="section-heading">
                    <div>
                      <h3>Quick Access</h3>
                      <p>Frequently used services</p>
                    </div>
                  </div>

                  <div className="quick-action-grid">

                    <button
                      onClick={() => handleNavigation("Fee Management")}
                    >
                      <div className="quick-icon purple">
                        <CreditCard size={21} />
                      </div>
                      <span>Pay Fees</span>
                    </button>

                    <button
                      onClick={() => handleNavigation("Library")}
                    >
                      <div className="quick-icon blue">
                        <BookOpen size={21} />
                      </div>
                      <span>Library</span>
                    </button>

                    <button
                      onClick={() => handleNavigation("Attendance")}
                    >
                      <div className="quick-icon green">
                        <CalendarCheck size={21} />
                      </div>
                      <span>Attendance</span>
                    </button>

                    <button
                      onClick={() => handleNavigation("Examinations")}
                    >
                      <div className="quick-icon orange">
                        <FileText size={21} />
                      </div>
                      <span>Results</span>
                    </button>

                  </div>
                </div>

              </section>

              {/* INCIDENTRA AI FAILURE SIMULATOR */}
              <section
                className="content-card"
                style={{ marginTop: "24px" }}
              >

                <div className="section-heading">

                  <div>
                    <h3>System Failure Simulator</h3>
                    <p>
                      Controlled test scenarios for application monitoring
                    </p>
                  </div>

                  <span className="attendance-badge">
                    DEMO MODE
                  </span>

                </div>

                <div className="quick-action-grid">

                  <button
                    onClick={simulateAttendanceFailure}
                    disabled={loading}
                  >
                    <div className="quick-icon orange">
                      <CalendarCheck size={21} />
                    </div>

                    <span>Attendance DB Failure</span>
                  </button>

                  <button
                    onClick={simulatePaymentFailure}
                    disabled={loading}
                  >
                    <div className="quick-icon purple">
                      <CreditCard size={21} />
                    </div>

                    <span>Payment Failure</span>
                  </button>

                  <button
                    onClick={simulateLoginFailures}
                    disabled={loading}
                  >
                    <div className="quick-icon blue">
                      <UserRound size={21} />
                    </div>

                    <span>Repeated Login Failures</span>
                  </button>

                  <button
                    onClick={simulateLibraryFailure}
                    disabled={loading}
                  >
                    <div className="quick-icon green">
                      <Library size={21} />
                    </div>

                    <span>Library Service Failure</span>
                  </button>

                </div>

                {loading && (
                  <p style={{ marginTop: "16px" }}>
                    <RefreshCw
                      size={16}
                      style={{
                        display: "inline",
                        marginRight: "8px",
                      }}
                    />
                    Sending test logs to INCIDENTRA AI...
                  </p>
                )}

                <p
                  style={{
                    marginTop: "18px",
                    fontSize: "12px",
                    opacity: 0.7,
                  }}
                >
                  <AlertTriangle
                    size={14}
                    style={{
                      display: "inline",
                      marginRight: "6px",
                    }}
                  />
                  Demo scenarios generate monitoring logs. They do not
                  intentionally damage or interrupt real college services.
                </p>

              </section>

              {/* FOOTER */}
              <footer className="dashboard-footer">
                <span>
                  © 2026 CVR CampusConnect · CVR College of Engineering
                </span>

                <span>
                  <MapPin size={13} />
                  Hyderabad, Telangana
                </span>
              </footer>

            </>

          ) : (

            /* INDIVIDUAL MODULE SCREENS */
            <>

              <section className="welcome-section">

                <div>
                  <div className="welcome-tag">
                    <span className="live-dot" />
                    STUDENT PORTAL
                  </div>

                  <h1>{activePage}</h1>

                  <p>
                    Welcome to your {activePage.toLowerCase()} module.
                  </p>
                </div>

                <button
                  className="profile-action"
                  onClick={() => handleNavigation("Dashboard")}
                >
                  <ArrowLeft size={16} />
                  Back to Dashboard
                </button>

              </section>

              {renderModule()}

              <footer className="dashboard-footer">
                <span>
                  © 2026 CVR CampusConnect · CVR College of Engineering
                </span>

                <span>
                  <MapPin size={13} />
                  Hyderabad, Telangana
                </span>
              </footer>

            </>

          )}

        </div>
      </main>
    </div>
  );
}

export default App;
 