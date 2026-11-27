package gui;

import auth.LoginService;
import javax.swing.*;
import java.awt.*;

public class LoginFrame extends JDialog {
    public LoginFrame(MainFrame owner,LoginService service){
        super(owner,"Login",true);setSize(370,190);setLocationRelativeTo(owner);setLayout(new BorderLayout(8,8));
        JPanel form=new JPanel(new GridLayout(2,2,8,8));form.setBorder(BorderFactory.createEmptyBorder(16,16,8,16));
        JTextField username=new JTextField();JPasswordField password=new JPasswordField();
        form.add(new JLabel("Username:"));form.add(username);form.add(new JLabel("Password:"));form.add(PasswordFieldToggle.wrap(password));add(form,BorderLayout.CENTER);
        JButton signIn=new JButton("Sign in");
        signIn.addActionListener(e->{try{
            LoginService.Result result=service.login(username.getText(),password.getPassword());
            switch(result.status()){
                case SUCCESS->{JOptionPane.showMessageDialog(this,"Login successful.");String name=username.getText().trim();dispose();owner.showDashboard(name);}
                case INVALID_CREDENTIALS->JOptionPane.showMessageDialog(this,"Invalid username or password.","Login failed",JOptionPane.WARNING_MESSAGE);
                case LOCKED->JOptionPane.showMessageDialog(this,"Account temporarily locked. Try again in about "+Math.max(1,result.retryAfterMillis()/1000)+" seconds.","Account locked",JOptionPane.WARNING_MESSAGE);
            }
        }catch(Exception ex){JOptionPane.showMessageDialog(this,"Login could not be completed: "+ex.getMessage());}
        finally{password.setText("");}});
        JPanel bottom=new JPanel();bottom.add(signIn);add(bottom,BorderLayout.SOUTH);
    }
}
