import React from "react";
import { MdOutlineSecurity, MdOutlineHealthAndSafety } from "react-icons/md";
import { FaFileMedical, FaCalendarCheck, FaHeadset } from "react-icons/fa";
import { FaVideo } from "react-icons/fa6";
import BrandItem from "./BrandItem";

const Brands = () => {
  return (
    <div className="grid lg:grid-cols-3  sm:grid-cols-2 grid-cols-1 gap-x-4 gap-y-10 pt-20 md:px-0 px-5">
      <BrandItem
        title="HIPAA Compliance"
        text="All patient data is protected with enterprise-grade encryption and strict access controls. SecureMed is fully HIPAA and GDPR compliant, ensuring your practice meets all regulatory requirements."
        icon={MdOutlineSecurity}
      />{" "}
      <BrandItem
        title="Electronic Health Records"
        text="Digitize and centralize patient records with our comprehensive EHR system. Access medical histories, lab results, and clinical notes in one secure, searchable platform."
        icon={FaFileMedical}
      />{" "}
      <BrandItem
        title="Telehealth Ready"
        text="Conduct secure video consultations with patients from anywhere. Our integrated telehealth module supports scheduling, notes, and follow-ups all in one workflow."
        icon={FaVideo}
      />{" "}
      <BrandItem
        title="e-Prescriptions"
        text="Issue, manage, and track prescriptions electronically. Reduce errors, save time, and ensure patients receive the right medications with our digital prescription system."
        icon={MdOutlineHealthAndSafety}
      />{" "}
      <BrandItem
        title="Appointment Scheduling"
        text="Streamline your practice with intelligent appointment scheduling. Patients can book online, receive reminders, and manage their visits through a self-service portal."
        icon={FaCalendarCheck}
      />{" "}
      <BrandItem
        title="24/7 Dedicated Support"
        text="Our healthcare-specialized support team is available around the clock. Get expert assistance with onboarding, technical issues, and workflow optimization whenever you need it."
        icon={FaHeadset}
      />
    </div>
  );
};

export default Brands;

