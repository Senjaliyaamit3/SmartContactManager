package com.smart.helper;

import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

@Component
public class SessionHelper {
	public void RemoveMessageFromSession()
	{
		try
		{
			System.out.println("Removing Message from Session");
			ServletRequestAttributes attributes =(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			
			if(attributes != null)
			{
				HttpServletRequest request=attributes.getRequest();
				HttpSession session=request.getSession(false);
				if(session != null)
				{
					session.removeAttribute("msg");
				}
			}
		}
		catch(Exception e)
		{
			e.printStackTrace();
		}
	}
}
