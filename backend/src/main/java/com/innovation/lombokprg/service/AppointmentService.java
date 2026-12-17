package com.innovation.lombokprg.service;
import java.util.List;

import com.innovation.lombokprg.model.Appointment;

public interface AppointmentService {
	Appointment insert(Appointment ap);
	Appointment search(Long apid);
	void delete(Long apid);
	Appointment update(Appointment ap);
	List<Appointment> getAll();
	List<Appointment> userappointments(String uname);
	
	

}
