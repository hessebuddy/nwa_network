import subprocess

#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-1.txt 72900 76500 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-2.txt 72900 76500 86400', shell=True)

#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 0 29700 44100', shell=True)

#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 29700 33300 47700', shell=True)

#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 36900 40500 54900 ', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 40500 44100 58500', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 44100 47700 62100', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 47700 51300 65700', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 51300 54900 69300', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 54900 58500 72900', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 58500 62100 76500', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 62100 65700 80100', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 65700 69300 86400', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 69300 72900 86400', shell=True)

subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-5.txt 72900 76500 86400', shell=True)

#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-6.txt 72900 76500 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-7.txt 72900 76500 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-8.txt 72900 76500 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 0 29700 44100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 29700 33300 47700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 33300 36900 51300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 36900 40500 54900 ', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 40500 44100 58500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 44100 47700 62100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 47700 51300 65700', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 51300 54900 69300', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 54900 58500 72900', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 58500 62100 76500', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 62100 65700 80100', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 65700 69300 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 69300 72900 86400', shell=True)
#
#subprocess.call('java -Djava.library.path=/Users/janel/Applications/IBM/ILOG/CPLEX_Studio125/cplex/bin/x86-64_darwin -Xmx13g -cp nwa_network.jar edu.illinois.iesys.network_ex.component.RobustMainForAllScenarios config1-9.txt 72900 76500 86400', shell=True)