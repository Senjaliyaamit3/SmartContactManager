package com.smart.controller;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.Principal;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.smart.dao.ContactRepository;
import com.smart.dao.UserRepository;
import com.smart.entities.Contact;
import com.smart.entities.User;
import com.smart.helper.Message;
import com.smart.helper.SessionHelper;
import jakarta.servlet.http.HttpSession;

@Controller
@RequestMapping("/user")
public class UserController {

    private final BCryptPasswordEncoder passwordEncoder;

    private final SessionHelper sessionHelper;

    private final DaoAuthenticationProvider authenticationProvider;
	
	@Autowired
	private UserRepository userRepository;
	
	@Autowired
	private ContactRepository contactRepository;


    UserController(DaoAuthenticationProvider authenticationProvider, SessionHelper sessionHelper, BCryptPasswordEncoder passwordEncoder) {
        this.authenticationProvider = authenticationProvider;
        this.sessionHelper = sessionHelper;
        this.passwordEncoder = passwordEncoder;
    }
	
	
	
//	Method for adding common data to response
	@ModelAttribute
	public void addCommonData(Model m,Principal principle)
	{
		String name = principle.getName();
		User user = userRepository.getUserByEmail(name);
		System.out.println("User : "+user);
		m.addAttribute("User", user);
	}
	
//	dashboard home
	@RequestMapping("/index")
	public String dashboard(Model model,Principal principal)
	{
		model.addAttribute("title", "User Dashboard");
		return "normal/user_dashboard";
	}
	
	
	
//	Open add form handler
	@GetMapping("/add-contact")
	public String openAddContactForm(Model model)
	{
		model.addAttribute("title","Add Contact");
		model.addAttribute("contact", new Contact());
		
		
		return "normal/add_contact_form";
	}
	
//	processing add contact form
	@PostMapping("/process-contact")
	public String processContact(
			@ModelAttribute Contact contact,
			@RequestParam("profileImage") MultipartFile file,
			Principal principal,HttpSession session){
		try
		{
			String name = principal.getName();
			User user = this.userRepository.getUserByEmail(name);
			
			if(file.isEmpty())
			{
	//			if the file is empty try your message
				System.out.println("File Is Empty");
				contact.setImage("contact.png");
			}
			else
			{
	//			upload the file to folder and update the name to contact
				contact.setImage(file.getOriginalFilename());
				
				File saveFile = new ClassPathResource("static/img").getFile();
				
				Path path = Paths.get(saveFile.getAbsoluteFile()+File.separator+file.getOriginalFilename());
				
				Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
				
				System.out.println("Image is Uploaded");
			}
			
			contact.setUser(user);
			user.getContact().add(contact);
			
			this.userRepository.save(user);		
			System.out.println("DATA "+contact);
			
			System.out.println("Added to data base");
			
	//		message success..............
			session.setAttribute("msg",new Message("Your Contact is Added !! Add more...","success"));
		}
		catch(Exception e)
		{
			System.out.println("ERROR " + e.getMessage());
			e.printStackTrace();
//			Error Message
			session.setAttribute("msg", new Message("Something went to wrong !! Try again...","danger"));
			
		}
		
		return "normal/add_contact_form";
	}
//	show contacts handler
//	per page = 5[n]
//	current page = 0[current]
	@GetMapping("/show-contacts/{page}")
	public String showContacts(@PathVariable("page") Integer page,Model m,Principal principal)
	{
		m.addAttribute("title", "Show User Contacts");		

	//		contact ki list ko bhejni hai	
		String userName = principal.getName();
		User user = this.userRepository.getUserByEmail(userName);
		
		Pageable pageable = PageRequest.of(page, 5);
		
		Page<Contact> contacts = this.contactRepository.findContactByUser(user.getId(),pageable);
		
		m.addAttribute("contacts",contacts);
		m.addAttribute("currentPage",page);
		m.addAttribute("totalPages", contacts.getTotalPages());
		
		return "normal/show_contacts";
	}
	// showing perticular contact details.
	@RequestMapping("/{cid}/contact")
	public String showContactDetail(@PathVariable("cid") Integer cId,Model model,Principal principal)
	{
		System.out.println("CID : "+cId);
		
		Optional<Contact> contactOptional = this.contactRepository.findById(cId);
		Contact contact = contactOptional.get();
		
		String Username=principal.getName();
		User user = this.userRepository.getUserByEmail(Username);
		
		if(user.getId() == contact.getUser().getId()){
			model.addAttribute("contact", contact);
			model.addAttribute("title", contact.getName());
		}
		
//		model.addAttribute("contact", contact);
		
		
		return "normal/contact_details";
	}
	
//	delete contact handler
	@GetMapping("/delete/{cid}")
	public String deleteContact(@PathVariable("cid") Integer cid,Model model,Principal principal,HttpSession session)
	{
		Optional<Contact> contactOptional = this.contactRepository.findById(cid);
		Contact contact = contactOptional.get();
		
//		check...Assignment...
		System.out.println("Contact "+contact.getCid());
//		contact.setUser(null);
		
		User user=this.userRepository.getUserByEmail(principal.getName());
		user.getContact().remove(contact);
		
		this.userRepository.save(user);
//		remove
//		img
		
//		this.contactRepository.delete(contact);
		
		
		session.setAttribute("msg", new Message("Contact Deleted Successfully...","success"));
		
		return "redirect:/user/show-contacts/0";
	}
	
//	Open Update Form Handler
	@PostMapping("/update-contact/{cid}")
	public String updateForm(@PathVariable("cid")Integer cid,Model m)
	{
		
		m.addAttribute("title", "Update Contact");
		Contact contact = this.contactRepository.findById(cid).get();
		
		m.addAttribute("contact", contact);
		
		return "normal/update_form";
	}
	
	//	update contact handler
	@RequestMapping(value="/process-update",method=RequestMethod.POST)
	public String updateHandler(@ModelAttribute Contact contact,
			@RequestParam("profileImage") MultipartFile file,
			Model m,
			Principal principal,
			HttpSession session)
	{
		try
		{
			System.out.println("CONTACT NAME : "+contact.getName());
			System.out.println("CONTACT ID : "+contact.getCid());
//			image...
			
//			old contact details
			Contact oldcontactDetail = this.contactRepository.findById(contact.getCid()).get();
			if(!file.isEmpty())
			{
//				file work...
//				rewrite
				
//				delete old photo
				
				File deleteFile = new ClassPathResource("static/img").getFile();
				File file1=new File(deleteFile,oldcontactDetail.getImage());
				file1.delete();
//				deleteFile.delete();
//				update new photo
				
				
				File saveFile=new ClassPathResource("static/img").getFile();
				
				Path path = Paths.get(saveFile.getAbsolutePath() + File.separator + file.getOriginalFilename());
				
				Files.copy(file.getInputStream(), path, StandardCopyOption.REPLACE_EXISTING);
				
				contact.setImage(file.getOriginalFilename());
			}
			else
			{
				contact.setImage(oldcontactDetail.getImage());
			}

			User user = this.userRepository.getUserByEmail(principal.getName());
			contact.setUser(user);
			
			this.contactRepository.save(contact);
			
			session.setAttribute("msg", new Message("Your Contact is updated....","success"));
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
		System.out.println("CONTACT NAME : "+contact.getName());
		System.out.println("CONTACT ID : "+contact.getCid());
		return "redirect:/user/"+contact.getCid()+"/contact";
	}
//	Your profile handler
	@GetMapping("/profile")
	public String yourProfile(Model model,Principal principal)
	{
		model.addAttribute("title", "Profile Page");
		
		String email = principal.getName();
		
		User user = this.userRepository.getUserByEmail(email);
		model.addAttribute("user", user);
		return "normal/profile";
	}
//	Goto Setting page
	@GetMapping("/setting")
	public String yourSetting(Model m,Principal principal)
	{
		m.addAttribute("title", "Setting");
		
		String name = principal.getName();
		User user = this.userRepository.getUserByEmail(name);
		m.addAttribute("user", user);
		return "normal/setting";
	}
	
//	Update password of User in Setting page
	@PostMapping("/update-settings")
	public String UpdatePassword(
			@RequestParam("email")String email,
			@RequestParam("password")String password,
			Principal principal,
			HttpSession session)
	{
		String name = principal.getName();
		User user = this.userRepository.getUserByEmail(name);
		
		user.setEmail(email);
		user.setPassword(passwordEncoder.encode(password));
		
		userRepository.save(user);
		session.setAttribute("msg", new Message("Account Details Updated Successfully","success"));
		return "redirect:/user/setting";
	}
}
