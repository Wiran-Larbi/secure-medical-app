import React from "react";
import CardSlider from "./CardSlider";

const State = () => {
  return (
    <div className="py-28">
      <div className="flex justify-between items-center md:px-0 px-4">
        <div className="flex flex-1 flex-col items-center justify-center gap-2">
          <span className="sm:text-4xl text-logoText text-slate-700 font-bold">
            50K+
          </span>
          <span className="text-slate-600 text-center sm:text-sm text-xs ">
            Patients Managed
          </span>
        </div>{" "}
        <div className="flex flex-1 flex-col items-center justify-center gap-2">
          <span className="sm:text-4xl text-logoText text-slate-700 font-bold">
            99.9%
          </span>
          <span className="text-slate-600 text-center  sm:text-sm text-xs">
            System Uptime
          </span>
        </div>{" "}
        <div className="flex flex-1 flex-col items-center justify-center gap-2">
          <span className="sm:text-4xl text-logoText text-slate-700 font-bold">
            100%
          </span>
          <span className="text-slate-600 text-center  sm:text-sm text-xs">
            HIPAA Compliant
          </span>
        </div>
      </div>
      <div className="mt-10 md:px-0 px-4">
        <h3 className="text-slate-700 text-2xl font-semibold pb-5 pt-6">
          Why Healthcare Teams Choose SecureMed
        </h3>

        <div className="flex md:flex-row flex-col md:gap-0 gap-16 justify-between">
          <ul className="list-disc sm:px-5 ps-10 text-slate-700 flex flex-col gap-5 flex-1 overflow-hidden">
            <li>Trusted by hundreds of healthcare facilities worldwide.</li>
            <li>Access patient records securely from any device, anywhere.</li>
            <li>
              Schedule and manage appointments with an intuitive calendar.
            </li>
            <li>
              Issue and track e-prescriptions digitally.
            </li>
            <li>50,000+ patients managed securely</li>
            <li>99.9% uptime guarantee</li>
            <li>Full HIPAA & GDPR compliance</li>
          </ul>
          <div className="flex-1 overflow-hidden">
            <CardSlider />
          </div>
        </div>
      </div>
    </div>
  );
};

export default State;
