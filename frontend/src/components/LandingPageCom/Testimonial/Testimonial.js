import React from "react";
import TestimonialItem from "./TestimonialItem";

const Testimonial = () => {
  return (
    <div className="grid lg:grid-cols-3 sm:grid-cols-2  grid-cols-1 gap-x-4 gap-y-10 md:px-0 px-5">
      <TestimonialItem
        title="Transformed Our Practice"
        text="SecureMed has completely streamlined how we manage patient records. The intuitive interface means our staff spent minimal time on training, and the HIPAA-compliant security gives us peace of mind every day."
        name="Dr. Sarah Mitchell"
        status="Chief of Medicine"
      />
      <TestimonialItem
        title="Outstanding EHR Platform"
        text="After evaluating multiple systems, SecureMed stood out for its reliability and ease of use. The appointment scheduling and e-prescription features have saved our clinic hours every week."
        name="Dr. James Okoye"
        status="Family Physician"
      />
      <TestimonialItem
        title="Best Support Team"
        text="The 24/7 support team is phenomenal. During our migration from paper records, they guided us through every step. Our patient satisfaction scores have improved significantly since adopting SecureMed."
        name="Rebecca Torres"
        status="Clinic Administrator"
      />
    </div>
  );
};

export default Testimonial;
