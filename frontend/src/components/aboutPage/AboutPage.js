import React from "react";
import { Link } from "react-router-dom";
import {
  FaFacebookF,
  FaTwitter,
  FaLinkedinIn,
  FaInstagram,
} from "react-icons/fa";
//import aboutImage from "./path/to/your/image.jpg"; // Add your image path here

const AboutPage = () => {
  return (
    <div className=" p-8   bg-gray-100 min-h-screen">
      <div className="md:w-1/2">
        <h1 className="text-4xl font-bold mb-4">About SecureMed</h1>
        <p className="mb-4">
          Welcome to SecureMed, the trusted platform for secure and compliant
          healthcare management. We empower medical professionals and
          healthcare facilities with the tools they need to deliver exceptional
          patient care. Our mission is to make healthcare data management
          seamless, secure, and accessible — so providers can focus on what
          matters most: their patients. With end-to-end encryption, HIPAA
          compliance, and an intuitive interface, SecureMed is built for
          modern medical teams.
        </p>

        <ul className="list-disc list-inside mb-4 text-sm px-6 py-2">
          <li className="mb-2">
            Full HIPAA and GDPR compliance with enterprise-grade encryption.
          </li>
          <li className="mb-2">
            Comprehensive electronic health records (EHR) with secure access controls.
          </li>
          <li className="mb-2">
            Integrated appointment scheduling, e-prescriptions, and telehealth.
          </li>
          <li className="mb-2">
            24/7 dedicated support from our healthcare technology specialists.
          </li>
        </ul>
        <div className="flex space-x-4 mt-10">
          <Link className="text-white rounded-full p-2 bg-customRed  " to="/">
            <FaFacebookF size={24} />
          </Link>
          <Link className="text-white rounded-full p-2 bg-customRed  " to="/">
            <FaTwitter size={24} />
          </Link>
          <Link className="text-white rounded-full p-2 bg-customRed  " to="/">
            <FaLinkedinIn size={24} />
          </Link>
          <Link className="text-white rounded-full p-2 bg-customRed  " to="/">
            <FaInstagram size={24} />
          </Link>
        </div>
      </div>
    </div>
  );
};

export default AboutPage;
