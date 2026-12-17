package com.innovation.lombokprg.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.innovation.lombokprg.model.Appointment;
import com.innovation.lombokprg.service.AppointmentService;

@RestController
@RequestMapping("/api")
public class AppintmentController {
	@Autowired
	private AppointmentService appService;
	
	@PostMapping("/appointments")
	public Appointment insert(@RequestBody Appointment ap)
	{
		return appService.insert(ap);
	}
	@GetMapping("/appointments")
	public List<Appointment> getAll()
	{
		return appService.getAll();
	}
	
	@GetMapping("/appointments/{apid}")
	public Appointment search(@PathVariable("apid")Long apid)
	{
		return appService.search(apid);
	}
	@DeleteMapping("/appointments/{apid}")
	public ResponseEntity<Void> delete(@PathVariable("apid")Long apid)
	{
		appService.delete(apid);
		return new ResponseEntity<Void> (HttpStatus.NO_CONTENT);
	}
	@PutMapping("/appointments/{apid}")
	public Appointment update(@PathVariable("apid")Long apid,@RequestBody Appointment ap)
	{
		ap.setAppid(apid);
		return appService.update(ap);
	}
	
	@GetMapping("/userappointments/{uname}")
	public List<Appointment> getbyuser(@PathVariable("uname")String uname)
	{
		return appService.userappointments(uname);
	}
	

}
