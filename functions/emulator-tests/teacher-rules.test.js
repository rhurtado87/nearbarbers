const { test, after } = require("node:test");
const { initializeTestEnvironment, assertFails, assertSucceeds } = require("@firebase/rules-unit-testing");
const { doc, setDoc, updateDoc, getDoc, getDocs, collection, query, where } = require("firebase/firestore");

test("teacher applications and classes require admin approval and ownership", async () => {
  const env = await initializeTestEnvironment({ projectId: "demo-nearbarbers" });
  after(() => env.cleanup());
  await env.withSecurityRulesDisabled(async context => {
    const db = context.firestore();
    await Promise.all([
      setDoc(doc(db, "users/teacher-rules-barber"), { role: "BARBER" }),
      setDoc(doc(db, "users/teacher-rules-other"), { role: "BARBER" }),
      setDoc(doc(db, "users/teacher-rules-client"), { role: "CLIENT" }),
    ]);
  });
  const barber = env.authenticatedContext("teacher-rules-barber").firestore();
  const other = env.authenticatedContext("teacher-rules-other").firestore();
  const client = env.authenticatedContext("teacher-rules-client").firestore();
  const admin = env.authenticatedContext("admin", { email: "zero3095@hotmail.com", email_verified: true }).firestore();
  const application = { countryCode: "MX", licenseNumber: "LIC-123", status: "PENDING", submissionId: "first" };
  const course = {
    teacherId: "teacher-rules-barber", teacherCountry: "MX", type: "COURSE", title: "Fade techniques",
    description: "", providerName: "Barber", imageUrl: "", location: "Mexico", dateLabel: "",
    actionUrl: "", tags: [], published: false, order: 0, createdAtMillis: 1, updatedAtMillis: 1,
  };
  const verification = db => doc(db, "teacherVerifications/teacher-rules-barber");
  const courseRef = db => doc(db, "academyContent/teacher-rules-course");

  await assertFails(setDoc(verification(barber), { ...application, licenseNumber: "" }));
  await assertFails(setDoc(verification(barber), { ...application, licenseNumber: "   " }));
  await assertFails(setDoc(doc(client, "teacherVerifications/teacher-rules-client"), application));
  await assertFails(setDoc(verification(barber), { ...application, status: "APPROVED" }));
  await assertSucceeds(setDoc(verification(barber), application));
  await assertFails(getDoc(verification(other)));
  await assertFails(updateDoc(verification(barber), { status: "APPROVED" }));
  await assertFails(setDoc(courseRef(barber), course));
  await assertSucceeds(updateDoc(verification(admin), { status: "APPROVED" }));
  await assertFails(setDoc(courseRef(barber), { ...course, actionUrl: "https://" }));
  await assertFails(setDoc(courseRef(barber), { ...course, actionUrl: "https://example.com/%bad" }));
  await assertFails(setDoc(courseRef(barber), { ...course, title: "   " }));
  await assertFails(setDoc(courseRef(barber), { ...course, teacherCountry: "US" }));
  await assertSucceeds(setDoc(courseRef(barber), course));
  await assertSucceeds(updateDoc(courseRef(barber), { actionUrl: "https://example.com/course" }));
  await assertSucceeds(getDocs(query(collection(barber, "academyContent"), where("teacherId", "==", "teacher-rules-barber"))));
  await assertFails(getDoc(courseRef(other)));
  await assertFails(updateDoc(courseRef(other), { published: true }));
  await assertSucceeds(updateDoc(courseRef(barber), { published: true }));
  await assertSucceeds(getDoc(courseRef(client)));
  await assertSucceeds(getDocs(query(collection(client, "academyContent"), where("published", "==", true))));
  await assertFails(updateDoc(courseRef(barber), { teacherId: "teacher-rules-other" }));
  await assertFails(setDoc(verification(barber), { ...application, countryCode: "US", licenseNumber: "", submissionId: "second" }));
  await assertSucceeds(setDoc(doc(other, "teacherVerifications/teacher-rules-other"), {
    countryCode: "US", licenseNumber: "", status: "PENDING", submissionId: "us",
  }));
  await assertSucceeds(updateDoc(doc(admin, "teacherVerifications/teacher-rules-other"), { status: "REJECTED" }));
  await assertSucceeds(setDoc(doc(other, "teacherVerifications/teacher-rules-other"), {
    countryCode: "MX", licenseNumber: "NEW-LICENSE", status: "PENDING", submissionId: "mexico",
  }));
});
