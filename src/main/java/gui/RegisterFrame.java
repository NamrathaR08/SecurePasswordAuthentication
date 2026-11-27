package gui;

import auth.RegistrationService;
import security.PasswordValidator;
import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class RegisterFrame extends JDialog {
    public RegisterFrame(MainFrame owner,RegistrationService service){
        super(owner,"Create account",true);setSize(430,290);setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8,8));
        JPanel form=new JPanel(new GridLayout(4,2,8,8));form.setBorder(BorderFactory.createEmptyBorder(16,16,8,16));
        JTextField username=new JTextField();JPasswordField password=new JPasswordField(),confirm=new JPasswordField();
        JLabel strength=new JLabel("Strength: —");
        form.add(new JLabel("Username:"));form.add(username);
        form.add(new JLabel("Password:"));form.add(PasswordFieldToggle.wrap(password));
        form.add(new JLabel("Confirm password:"));form.add(PasswordFieldToggle.wrap(confirm));
        form.add(new JLabel("Password strength:"));form.add(strength);add(form,BorderLayout.CENTER);
        password.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            private void update(){char[] p=password.getPassword();strength.setText("Strength: "+PasswordValidator.strength(p));Arrays.fill(p,'\0');}
            public void insertUpdate(javax.swing.event.DocumentEvent e){update();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){update();}
            public void changedUpdate(javax.swing.event.DocumentEvent e){update();}
        });
        JButton create=new JButton("Register");
        create.addActionListener(e->{char[] p=password.getPassword(),c=confirm.getPassword();
            try{service.register(username.getText(),p,c);JOptionPane.showMessageDialog(this,"Account created successfully.");dispose();}
            catch(Exception ex){JOptionPane.showMessageDialog(this,ex.getMessage(),"Registration failed",JOptionPane.WARNING_MESSAGE);}
            finally{password.setText("");confirm.setText("");}});
        JPanel bottom=new JPanel();bottom.add(create);add(bottom,BorderLayout.SOUTH);
    }
}
